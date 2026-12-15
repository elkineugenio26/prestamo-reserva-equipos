package edu.unit5.labloans.security;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import edu.unit5.labloans.adapters.in.security.AuthController;
import edu.unit5.labloans.config.SecurityConfig;

/**
 * Reglas de autorización por ruta con usuario simulado (@WithMockUser).
 * Demuestra 401/403/permitido bajo ese usuario; NO demuestra login real, hashing ni persistencia
 * (eso está en SecurityIntegrationTest). Las rutas de negocio aún no tienen controlador aquí:
 * "permitido" significa que la seguridad deja pasar (no 401/403).
 */
@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, SecurityTestConfig.class})
class SecurityRulesTest {

    @Autowired MockMvc mvc;

    private int statusOf(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req).andReturn().getResponse().getStatus();
    }

    private void assertAllowed(MockHttpServletRequestBuilder req) throws Exception {
        int s = statusOf(req);
        assertTrue(s != 401 && s != 403, "debería estar permitido, fue " + s);
    }

    // ---- anónimo ----

    @Test
    void anonymousGets401OnProtectedRoutes() throws Exception {
        mvc.perform(get("/api/requests")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/units")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/units").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/requests/1/approve").with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousCanReachPublicEndpoints() throws Exception {
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk());
    }

    // ---- SOLICITANTE ----

    @Test
    @WithMockUser(username = "sol.ana", roles = "SOLICITANTE")
    void solicitanteCannotAdministerOrDecide() throws Exception {
        mvc.perform(post("/api/units").with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(put("/api/units/1").with(csrf())).andExpect(status().isForbidden());
        for (String action : new String[] {"approve", "reject", "deliver", "return"}) {
            mvc.perform(post("/api/requests/1/" + action).with(csrf())).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithMockUser(username = "sol.ana", roles = "SOLICITANTE")
    void solicitanteCanCreateCancelAndQuery() throws Exception {
        assertAllowed(post("/api/requests").with(csrf()));
        assertAllowed(post("/api/requests/1/cancel").with(csrf()));
        assertAllowed(get("/api/requests"));
        assertAllowed(get("/api/units"));
    }

    // ---- LABORATORISTA ----

    @Test
    @WithMockUser(username = "lab.carla", roles = "LABORATORISTA")
    void laboratoristaCannotCreateOrCancelRequests() throws Exception {
        mvc.perform(post("/api/requests").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/requests/1/cancel").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "lab.carla", roles = "LABORATORISTA")
    void laboratoristaCanAdministerAndDecide() throws Exception {
        assertAllowed(post("/api/units").with(csrf()));
        assertAllowed(put("/api/units/1").with(csrf()));
        for (String action : new String[] {"approve", "reject", "deliver", "return"}) {
            assertAllowed(post("/api/requests/1/" + action).with(csrf()));
        }
    }

    // ---- por defecto ----

    @Test
    @WithMockUser(username = "lab.carla", roles = "LABORATORISTA")
    void unknownApiRoutesAreDenied() throws Exception {
        mvc.perform(get("/api/admin/secret")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "sol.ana", roles = "SOLICITANTE")
    void meReturnsActorFromServerSession() throws Exception {
        mvc.perform(get("/api/auth/me").param("username", "lab.carla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sol.ana"))
                .andExpect(jsonPath("$.role").value("SOLICITANTE"));
    }
}
