package edu.unit5.labloans.security;

import static edu.unit5.labloans.security.SecurityTestConfig.TEST_PASSWORD;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import edu.unit5.labloans.adapters.in.security.AuthController;
import edu.unit5.labloans.adapters.in.security.DemoAccountsSeeder;
import edu.unit5.labloans.config.SecurityConfig;
import edu.unit5.labloans.domain.model.UserAccount;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/**
 * Seguridad integrada: cadena real de Spring Security, login real contra hash bcrypt,
 * sesión server-side y CSRF con tokens reales (SIN mock-user ni csrf() simulado).
 * El almacén de cuentas es en memoria; la persistencia de usuarios en PostgreSQL
 * se prueba en el adaptador JPA.
 */
@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, SecurityTestConfig.class})
@TestPropertySource(properties = "app.demo.password=" + TEST_PASSWORD)
class SecurityIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository accounts;
    @Autowired PasswordEncoder encoder;
    @Autowired DemoAccountsSeeder seeder;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        seeder.seed();
        session = new MockHttpSession();
    }

    // ---------- helpers ----------

    private record Csrf(String header, String token) { }

    private Csrf fetchCsrf() throws Exception {
        String body = mvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return new Csrf(JsonPath.read(body, "$.headerName"), JsonPath.read(body, "$.token"));
    }

    private ResultActions login(String user, String password, Csrf csrf) throws Exception {
        var req = post("/api/auth/login").session(session)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", user).param("password", password);
        if (csrf != null) {
            req.header(csrf.header(), csrf.token());
        }
        return mvc.perform(req);
    }

    private ResultActions logout(Csrf csrf) throws Exception {
        var req = post("/api/auth/logout").session(session);
        if (csrf != null) {
            req.header(csrf.header(), csrf.token());
        }
        return mvc.perform(req);
    }

    // ---------- PasswordEncoder y cuentas sintéticas ----------

    @Test
    void demoAccountsAreStoredWithAdaptiveHashNotPlainText() {
        UserAccount ana = accounts.findByUsername("sol.ana").orElseThrow();
        assertNotEquals(TEST_PASSWORD, ana.passwordHash());
        assertTrue(ana.passwordHash().startsWith("{bcrypt}"), ana.passwordHash());
        assertTrue(encoder.matches(TEST_PASSWORD, ana.passwordHash()));
        assertTrue(accounts.findByUsername("lab.carla").isPresent());
    }

    @Test
    void seederIsIdempotent() {
        String before = accounts.findByUsername("sol.ana").orElseThrow().passwordHash();
        seeder.seed();
        assertEquals(before, accounts.findByUsername("sol.ana").orElseThrow().passwordHash());
    }

    // ---------- login / sesión ----------

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void loginWithValidCredentialsOpensSession() throws Exception {
        login("sol.ana", TEST_PASSWORD, fetchCsrf())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sol.ana"))
                .andExpect(jsonPath("$.role").value("SOLICITANTE"));

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sol.ana"))
                .andExpect(jsonPath("$.role").value("SOLICITANTE"));
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        login("sol.ana", "incorrecta", fetchCsrf())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownUserIs401() throws Exception {
        login("no.existe", TEST_PASSWORD, fetchCsrf()).andExpect(status().isUnauthorized());
    }

    // Nota: la protección contra fijación de sesión (ChangeSessionIdAuthenticationStrategy) es la
    // predeterminada de Spring Security y se ve en los logs TRACE del login; MockHttpSession no refleja
    // el cambio de id, así que se comprobará en el smoke test con servidor real.

    // ---------- CSRF ----------

    @Test
    void loginWithoutCsrfTokenIsRejected() throws Exception {
        fetchCsrf(); // hay token en sesión, pero no se envía
        login("sol.ana", TEST_PASSWORD, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void loginWithInvalidCsrfTokenIsRejected() throws Exception {
        Csrf real = fetchCsrf();
        login("sol.ana", TEST_PASSWORD, new Csrf(real.header(), "token-falso"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test
    void mutationWithoutOrWithInvalidTokenIsRejectedAndValidAccepted() throws Exception {
        login("sol.ana", TEST_PASSWORD, fetchCsrf()).andExpect(status().isOk());
        Csrf csrf = fetchCsrf();

        logout(null).andExpect(status().isForbidden());
        logout(new Csrf(csrf.header(), "token-falso")).andExpect(status().isForbidden());
        // las mutaciones rechazadas no cerraron la sesión
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());

        logout(csrf).andExpect(status().isNoContent());
    }

    @Test
    void csrfTokenIsRenewedAfterLogin() throws Exception {
        Csrf beforeLogin = fetchCsrf();
        login("sol.ana", TEST_PASSWORD, beforeLogin).andExpect(status().isOk());

        // el token previo al login ya no sirve
        logout(beforeLogin).andExpect(status().isForbidden());

        // se obtiene uno nuevo y funciona
        logout(fetchCsrf()).andExpect(status().isNoContent());
    }

    @Test
    void logoutEndsSessionAndNewTokenIsNeeded() throws Exception {
        login("lab.carla", TEST_PASSWORD, fetchCsrf()).andExpect(status().isOk());
        Csrf beforeLogout = fetchCsrf();
        logout(beforeLogout).andExpect(status().isNoContent());

        assertTrue(session.isInvalid(), "la sesión se invalida");
        session = new MockHttpSession(); // el navegador sigue sin sesión
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());

        // el token anterior al logout no sirve para volver a entrar; uno nuevo sí
        login("lab.carla", TEST_PASSWORD, beforeLogout).andExpect(status().isForbidden());
        login("lab.carla", TEST_PASSWORD, fetchCsrf()).andExpect(status().isOk());
    }
}
