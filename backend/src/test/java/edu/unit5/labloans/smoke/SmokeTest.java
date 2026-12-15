package edu.unit5.labloans.smoke;

import static org.junit.jupiter.api.Assertions.*;

import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.jayway.jsonpath.JsonPath;

import edu.unit5.labloans.application.fakes.MutableClock;

/**
 * Smoke integrado: servidor HTTP real + Spring Security real + PostgreSQL de prueba aislado.
 * Recorre health → reservar → aprobar → entregar → devolver con login/logout reales, cookie
 * de sesión y tokens CSRF reales. Requiere Docker en marcha.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.demo.password=" + SmokeTest.DEMO_PASSWORD)
@Testcontainers(disabledWithoutDocker = true)
@Import(SmokeTest.ClockConfig.class)
class SmokeTest {

    static final String DEMO_PASSWORD = "clave-sintetica-smoke";
    static final Instant NOW = Instant.parse("2030-05-04T08:00:00Z");

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @TestConfiguration
    static class ClockConfig {
        /** Reloj controlable: permite "llegar" al periodo de entrega sin esperar. */
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW);
        }
    }

    @LocalServerPort int port;
    @Autowired MutableClock clock;

    private CookieManager cookies;
    private HttpClient http;

    @BeforeEach
    void newBrowser() {
        cookies = new CookieManager();
        http = HttpClient.newBuilder().cookieHandler(cookies).build();
        clock.set(NOW);
    }

    // ---------- cliente HTTP mínimo ----------

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest.Builder req) throws Exception {
        return http.send(req.timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getReq(String path) throws Exception {
        return send(HttpRequest.newBuilder(uri(path)).GET());
    }

    private String[] csrf() throws Exception {
        String body = getReq("/api/auth/csrf").body();
        return new String[] {JsonPath.read(body, "$.headerName"), JsonPath.read(body, "$.token")};
    }

    private HttpResponse<String> postJson(String path, String json) throws Exception {
        String[] t = csrf();
        return send(HttpRequest.newBuilder(uri(path)).header(t[0], t[1])
                .header("Content-Type", "application/json")
                .POST(json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> login(String user) throws Exception {
        String[] t = csrf();
        String form = "username=" + URLEncoder.encode(user, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(DEMO_PASSWORD, StandardCharsets.UTF_8);
        return send(HttpRequest.newBuilder(uri("/api/auth/login")).header(t[0], t[1])
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)));
    }

    private void logout() throws Exception {
        assertEquals(204, postJson("/api/auth/logout", null).statusCode());
    }

    private String sessionId() {
        return cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("JSESSIONID")).map(HttpCookie::getValue)
                .findFirst().orElse(null);
    }

    private static long id(HttpResponse<String> r) {
        return ((Number) JsonPath.read(r.body(), "$.id")).longValue();
    }

    // ---------- pruebas ----------

    @Test
    void healthChecksDatabase() throws Exception {
        HttpResponse<String> r = getReq("/api/health");
        assertEquals(200, r.statusCode());
        assertEquals("UP", JsonPath.read(r.body(), "$.db"));
    }

    @Test
    void anonymousIsRejectedAndLoginUsesRealHashInDatabase() throws Exception {
        assertEquals(401, getReq("/api/requests").statusCode());

        String[] t = csrf();
        String before = sessionId();
        assertEquals(200, login("sol.ana").statusCode());
        assertNotEquals(before, sessionId(), "el id de sesión cambia al iniciar sesión (anti fijación)");
        assertEquals(200, getReq("/api/auth/me").statusCode());

        // el token previo al login ya no sirve; sin token tampoco
        HttpResponse<String> stale = send(HttpRequest.newBuilder(uri("/api/auth/logout"))
                .header(t[0], t[1]).POST(HttpRequest.BodyPublishers.noBody()));
        assertEquals(403, stale.statusCode());
        assertEquals(403, send(HttpRequest.newBuilder(uri("/api/auth/logout"))
                .POST(HttpRequest.BodyPublishers.noBody())).statusCode());

        logout();
        assertEquals(401, getReq("/api/auth/me").statusCode());
    }

    @Test
    void fullCycleReserveApproveDeliverReturn() throws Exception {
        // LABORATORISTA crea la unidad
        assertEquals(200, login("lab.carla").statusCode());
        HttpResponse<String> unit = postJson("/api/units",
                "{\"code\":\"SMK-" + System.nanoTime() + "\",\"name\":\"Proyector smoke\",\"type\":\"PROYECTOR\"}");
        assertEquals(201, unit.statusCode(), unit.body());
        long unitId = id(unit);
        logout();

        // SOLICITANTE reserva
        assertEquals(200, login("sol.ana").statusCode());
        Instant start = NOW.plus(Duration.ofHours(2));
        Instant end = NOW.plus(Duration.ofHours(4));
        HttpResponse<String> created = postJson("/api/requests",
                "{\"unitId\":" + unitId + ",\"startAt\":\"" + start + "\",\"endAt\":\"" + end + "\"}");
        assertEquals(201, created.statusCode(), created.body());
        long requestId = id(created);
        assertEquals("sol.ana", JsonPath.read(created.body(), "$.requester"));
        logout();

        // LABORATORISTA aprueba, entrega (dentro del periodo) y registra devolución
        assertEquals(200, login("lab.carla").statusCode());
        assertEquals(200, postJson("/api/requests/" + requestId + "/approve", null).statusCode());
        assertEquals(409, postJson("/api/requests/" + requestId + "/deliver", null).statusCode(),
                "antes del inicio no se puede entregar");
        clock.set(start);
        assertEquals(200, postJson("/api/requests/" + requestId + "/deliver", null).statusCode());
        clock.set(end.plus(Duration.ofMinutes(30)));
        HttpResponse<String> returned = postJson("/api/requests/" + requestId + "/return", null);
        assertEquals(200, returned.statusCode(), returned.body());

        // estado e historial leídos de nuevo desde PostgreSQL
        HttpResponse<String> reloaded = getReq("/api/requests/" + requestId);
        assertEquals("DEVUELTA", JsonPath.read(reloaded.body(), "$.status"));
        assertEquals(4, (int) JsonPath.read(reloaded.body(), "$.history.length()"));
        assertNotNull(JsonPath.read(reloaded.body(), "$.returnedAt"));
        logout();
    }
}
