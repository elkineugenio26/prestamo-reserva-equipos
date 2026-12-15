package edu.unit5.labloans.adapters.persistence;

import static edu.unit5.labloans.domain.Fixtures.T0;
import static edu.unit5.labloans.domain.Fixtures.h;
import static edu.unit5.labloans.domain.Fixtures.period;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.domain.model.UserAccount;
import edu.unit5.labloans.ports.out.LoanRequestRepository;
import edu.unit5.labloans.ports.out.UnitRepository;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/**
 * Integración de adaptadores contra un PostgreSQL de prueba AISLADO (Testcontainers):
 * mapeo, esquema Flyway, historial y restricciones reales. Requiere Docker en marcha.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PersistenceAdapterTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired UnitRepository units;
    @Autowired LoanRequestRepository requests;
    @Autowired UserAccountRepository users;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE loan_request_history, loan_request, equipment_unit, app_user RESTART IDENTITY CASCADE");
        users.save(new UserAccount(null, "sol.ana", "{bcrypt}hash-sintetico", Role.SOLICITANTE));
        users.save(new UserAccount(null, "sol.beto", "{bcrypt}hash-sintetico", Role.SOLICITANTE));
    }

    private Unit laptop(String code) {
        return units.save(Unit.newUnit(code, "Laptop " + code, "LAPTOP", "Sintética"));
    }

    @Test
    void unitIsPersistedAndUpdated() {
        Unit saved = laptop("LAP-01");
        assertNotNull(saved.id());

        units.save(saved.withStatus(OperationalStatus.FUERA_DE_SERVICIO).deactivate());

        Unit reloaded = units.findById(saved.id()).orElseThrow();
        assertEquals(OperationalStatus.FUERA_DE_SERVICIO, reloaded.status());
        assertFalse(reloaded.active());
        assertEquals("Sintética", reloaded.description());
        assertEquals(1, units.findAll().size());
    }

    @Test
    void duplicateUnitCodeIsRejectedByDatabase() {
        laptop("LAP-01");
        assertThrows(DataIntegrityViolationException.class, () -> laptop("LAP-01"));
    }

    @Test
    void requestAndFullHistoryArePersisted() {
        Unit unit = laptop("LAP-01");
        LoanRequest r = requests.save(LoanRequest.newPending(unit.id(), "sol.ana", period(1, 3), "clase", T0));

        r = requests.save(r.apply(RequestAction.APROBAR, h(0), "lab.carla"));
        r = requests.save(r.apply(RequestAction.ENTREGAR, h(1), "lab.carla"));
        requests.save(r.apply(RequestAction.DEVOLVER, h(4), "lab.carla"));

        LoanRequest reloaded = requests.findById(r.id()).orElseThrow();
        assertEquals(RequestStatus.DEVUELTA, reloaded.status());
        assertEquals(h(1), reloaded.deliveredAt());
        assertEquals(h(4), reloaded.returnedAt());
        assertEquals("clase", reloaded.reason());
        assertEquals(List.of(RequestStatus.PENDIENTE, RequestStatus.APROBADA, RequestStatus.ENTREGADA,
                RequestStatus.DEVUELTA), reloaded.history().stream().map(c -> c.to()).toList());
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM loan_request_history", Integer.class));
    }

    @Test
    void databaseRejectsTwoApprovedOverlappingRequests() {
        Unit unit = laptop("LAP-01");
        LoanRequest a = requests.save(LoanRequest.newPending(unit.id(), "sol.ana", period(1, 3), null, T0));
        LoanRequest b = requests.save(LoanRequest.newPending(unit.id(), "sol.beto", period(2, 4), null, T0));
        requests.save(a.apply(RequestAction.APROBAR, h(0), "lab.carla"));

        // aunque el core se saltara (carrera entre dos aprobaciones), la base lo impide
        assertThrows(DataIntegrityViolationException.class,
                () -> requests.save(b.apply(RequestAction.APROBAR, h(0), "lab.carla")));
    }

    @Test
    void contiguousApprovedRequestsAreAllowedByDatabase() {
        Unit unit = laptop("LAP-01");
        LoanRequest a = requests.save(LoanRequest.newPending(unit.id(), "sol.ana", period(1, 3), null, T0));
        LoanRequest b = requests.save(LoanRequest.newPending(unit.id(), "sol.beto", period(3, 5), null, T0));
        requests.save(a.apply(RequestAction.APROBAR, h(0), "lab.carla"));
        assertDoesNotThrow(() -> requests.save(b.apply(RequestAction.APROBAR, h(0), "lab.carla")));
    }

    @Test
    void searchFiltersMatchTheDomainFilter() {
        Unit lap1 = laptop("LAP-01");
        Unit lap2 = laptop("LAP-02");
        LoanRequest a = requests.save(LoanRequest.newPending(lap1.id(), "sol.ana", period(1, 3), null, T0));
        requests.save(LoanRequest.newPending(lap2.id(), "sol.beto", period(10, 12), null, T0));
        requests.save(a.apply(RequestAction.APROBAR, h(0), "lab.carla"));

        assertEquals(2, requests.search(RequestFilter.none()).size());
        assertEquals(1, requests.search(new RequestFilter(RequestStatus.APROBADA, null, null, null, null)).size());
        assertEquals(1, requests.search(new RequestFilter(null, lap2.id(), null, null, null)).size());
        assertEquals(1, requests.search(new RequestFilter(null, null, "sol.ana", null, null)).size());
        assertEquals(1, requests.search(new RequestFilter(null, null, null, h(11), h(20))).size());
        assertEquals(0, requests.search(new RequestFilter(null, null, null, h(3), h(10))).size(),
                "rango que solo toca extremos no coincide");
        assertEquals(1, requests.findByUnitId(lap1.id()).size());
        assertEquals(1, requests.findByRequester("sol.beto").size());
    }

    @Test
    void userAccountsArePersistedWithHash() {
        UserAccount ana = users.findByUsername("sol.ana").orElseThrow();
        assertEquals(Role.SOLICITANTE, ana.role());
        assertTrue(ana.passwordHash().startsWith("{bcrypt}"));
        assertTrue(users.findByUsername("no.existe").isEmpty());
    }
}
