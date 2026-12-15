package edu.unit5.labloans.adapters.web;

import static edu.unit5.labloans.domain.Fixtures.h;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

import edu.unit5.labloans.adapters.in.web.LoanRequestController;
import edu.unit5.labloans.adapters.in.web.UnitController;
import edu.unit5.labloans.config.SecurityConfig;

/**
 * Pruebas web/controlador: rutas, validación, 401/403, permisos por perfil y aislamiento de
 * propiedad. Usuario simulado (mock-user) y puertos en memoria: NO prueban login real,
 * hashing ni PostgreSQL (eso está en SecurityIntegrationTest y SmokeTest).
 */
@WebMvcTest(controllers = {UnitController.class, LoanRequestController.class})
@Import({SecurityConfig.class, WebTestConfig.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WebApiTest {

    private static final RequestPostProcessor ANA = user("sol.ana").roles("SOLICITANTE");
    private static final RequestPostProcessor BETO = user("sol.beto").roles("SOLICITANTE");
    private static final RequestPostProcessor CARLA = user("lab.carla").roles("LABORATORISTA");

    @Autowired MockMvc mvc;

    // ---------- helpers ----------

    private long createUnit(String code) throws Exception {
        String body = mvc.perform(post("/api/units").with(CARLA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"Laptop " + code + "\",\"type\":\"LAPTOP\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private String requestJson(long unitId, int fromHour, int toHour) {
        return "{\"unitId\":" + unitId + ",\"startAt\":\"" + h(fromHour) + "\",\"endAt\":\"" + h(toHour) + "\"}";
    }

    private long createRequest(RequestPostProcessor who, long unitId, int fromHour, int toHour) throws Exception {
        String body = mvc.perform(post("/api/requests").with(who).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(requestJson(unitId, fromHour, toHour)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    // ---------- 401 / 403 / permitido ----------

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/units")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/requests")).andExpect(status().isUnauthorized());
    }

    @Test
    void solicitanteCannotManageCatalog() throws Exception {
        mvc.perform(post("/api/units").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X\",\"name\":\"X\",\"type\":\"X\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void laboratoristaManagesCatalog() throws Exception {
        long id = createUnit("LAP-01");
        mvc.perform(post("/api/units/" + id + "/out-of-service").with(CARLA).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FUERA_DE_SERVICIO"));
        mvc.perform(post("/api/units/" + id + "/deactivate").with(CARLA).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/units").with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void laboratoristaCannotCreateRequests() throws Exception {
        long unit = createUnit("LAP-01");
        mvc.perform(post("/api/requests").with(CARLA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(requestJson(unit, 1, 2)))
                .andExpect(status().isForbidden());
    }

    // ---------- propiedad ----------

    @Test
    void ownerComesFromSessionEvenIfClientSendsAnother() throws Exception {
        long unit = createUnit("LAP-01");
        String json = "{\"unitId\":" + unit + ",\"startAt\":\"" + h(1) + "\",\"endAt\":\"" + h(2)
                + "\",\"requester\":\"sol.beto\",\"userId\":99}";
        mvc.perform(post("/api/requests").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requester").value("sol.ana"))
                .andExpect(jsonPath("$.status").value("PENDIENTE"))
                .andExpect(jsonPath("$.unitName").value("Laptop LAP-01"));
    }

    @Test
    void solicitanteCannotSeeOrCancelOthersRequests() throws Exception {
        long unit = createUnit("LAP-01");
        long anas = createRequest(ANA, unit, 1, 2);
        createRequest(BETO, unit, 3, 4);

        mvc.perform(get("/api/requests/" + anas).with(BETO)).andExpect(status().isForbidden());
        mvc.perform(get("/api/requests/" + anas + "/history").with(BETO)).andExpect(status().isForbidden());
        mvc.perform(post("/api/requests/" + anas + "/cancel").with(BETO).with(csrf()))
                .andExpect(status().isForbidden());

        // aunque pida las de Ana, Beto solo recibe las suyas
        mvc.perform(get("/api/requests").param("requester", "sol.ana").with(BETO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].requester").value("sol.beto"));

        // la solicitud de Ana sigue intacta
        mvc.perform(get("/api/requests/" + anas).with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDIENTE"));
    }

    @Test
    void laboratoristaListsAllAndFilters() throws Exception {
        long unit = createUnit("LAP-01");
        createRequest(ANA, unit, 1, 2);
        long betos = createRequest(BETO, unit, 3, 4);
        mvc.perform(post("/api/requests/" + betos + "/approve").with(CARLA).with(csrf()))
                .andExpect(status().isOk());

        mvc.perform(get("/api/requests").with(CARLA)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/requests").param("status", "APROBADA").with(CARLA))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].requester").value("sol.beto"));
        mvc.perform(get("/api/requests").param("requester", "sol.ana").with(CARLA))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/requests").param("from", h(3).toString()).param("to", h(10).toString()).with(CARLA))
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ---------- reglas y errores ----------

    @Test
    void overlappingApprovalIs409ButContiguousIsOk() throws Exception {
        long unit = createUnit("LAP-01");
        long a = createRequest(ANA, unit, 1, 3);
        long b = createRequest(BETO, unit, 2, 4);
        long c = createRequest(BETO, unit, 3, 5);

        mvc.perform(post("/api/requests/" + a + "/approve").with(CARLA).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/requests/" + b + "/approve").with(CARLA).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PERIOD_CONFLICT"));
        mvc.perform(post("/api/requests/" + c + "/approve").with(CARLA).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROBADA"));
    }

    @Test
    void invalidTransitionIs409() throws Exception {
        long unit = createUnit("LAP-01");
        long r = createRequest(ANA, unit, 1, 2);
        mvc.perform(post("/api/requests/" + r + "/return").with(CARLA).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void availabilityEndpoint() throws Exception {
        long unit = createUnit("LAP-01");
        long r = createRequest(ANA, unit, 2, 4);
        mvc.perform(post("/api/requests/" + r + "/approve").with(CARLA).with(csrf())).andExpect(status().isOk());

        mvc.perform(get("/api/units/" + unit + "/availability")
                        .param("from", h(3).toString()).param("to", h(5).toString()).with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
        mvc.perform(get("/api/units/" + unit + "/availability")
                        .param("from", h(4).toString()).param("to", h(6).toString()).with(ANA))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void validationErrorsAre400() throws Exception {
        long unit = createUnit("LAP-01");
        mvc.perform(post("/api/requests").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(requestJson(unit, 3, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
        mvc.perform(post("/api/requests").with(ANA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"startAt\":\"" + h(1) + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/units").with(CARLA).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/requests").param("status", "INVENTADO").with(CARLA))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdsAre404() throws Exception {
        mvc.perform(get("/api/units/999").with(ANA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(post("/api/requests/999/approve").with(CARLA).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void datesAreIsoStrings() throws Exception {
        long unit = createUnit("LAP-01");
        long r = createRequest(ANA, unit, 1, 2);
        mvc.perform(get("/api/requests/" + r).with(ANA))
                .andExpect(jsonPath("$.startAt").value(h(1).toString()))
                .andExpect(jsonPath("$.history[0].to").value("PENDIENTE"));
    }
}
