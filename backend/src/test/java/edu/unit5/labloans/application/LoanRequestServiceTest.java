package edu.unit5.labloans.application;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unit5.labloans.application.fakes.InMemoryLoanRequestRepository;
import edu.unit5.labloans.application.fakes.InMemoryUnitRepository;
import edu.unit5.labloans.application.fakes.MutableClock;
import edu.unit5.labloans.domain.exception.ForbiddenException;
import edu.unit5.labloans.domain.exception.InvalidTransitionException;
import edu.unit5.labloans.domain.exception.NotFoundException;
import edu.unit5.labloans.domain.exception.PeriodConflictException;
import edu.unit5.labloans.domain.exception.RequesterBlockedException;
import edu.unit5.labloans.domain.exception.UnitUnavailableException;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.ports.in.CreateLoanRequestCommand;

/**
 * Casos de uso con repositorios en memoria y reloj controlable.
 * Demuestra la coordinación; NO demuestra persistencia en PostgreSQL.
 */
class LoanRequestServiceTest {

    private InMemoryUnitRepository units;
    private InMemoryLoanRequestRepository requests;
    private MutableClock clock;
    private LoanRequestService service;
    private Unit laptop;

    @BeforeEach
    void setUp() {
        units = new InMemoryUnitRepository();
        requests = new InMemoryLoanRequestRepository();
        clock = new MutableClock(T0);
        service = new LoanRequestService(requests, units, clock);
        laptop = units.save(Unit.newUnit("LAP-01", "Laptop Dell", "LAPTOP", null));
    }

    private CreateLoanRequestCommand cmd(long fromHour, long toHour) {
        return new CreateLoanRequestCommand(laptop.id(), h(fromHour), h(toHour), "práctica");
    }

    @Test
    void fullLifecycleKeepsHistory() {
        LoanRequest r = service.create(ANA, cmd(1, 3));
        service.approve(CARLA, r.id());
        clock.set(h(1));
        service.deliver(CARLA, r.id());
        clock.set(h(3));
        LoanRequest done = service.registerReturn(CARLA, r.id());

        assertEquals(RequestStatus.DEVUELTA, done.status());
        assertEquals(List.of(RequestStatus.PENDIENTE, RequestStatus.APROBADA, RequestStatus.ENTREGADA,
                        RequestStatus.DEVUELTA),
                done.history().stream().map(c -> c.to()).toList());
        assertEquals(h(3), done.returnedAt());
    }

    @Test
    void ownerComesFromActorNotFromClient() {
        LoanRequest r = service.create(ANA, cmd(1, 3));
        assertEquals("sol.ana", requests.findById(r.id()).orElseThrow().requester());
    }

    @Test
    void solicitanteSeesOnlyOwnRequests() {
        LoanRequest mine = service.create(ANA, cmd(1, 2));
        LoanRequest theirs = service.create(BETO, cmd(2, 3));

        // aunque intente filtrar por otro solicitante, solo recibe lo suyo
        var visible = service.search(ANA, new RequestFilter(null, null, "sol.beto", null, null));
        assertEquals(List.of(mine.id()), visible.stream().map(LoanRequest::id).toList());

        assertThrows(ForbiddenException.class, () -> service.get(ANA, theirs.id()));
        assertThrows(ForbiddenException.class, () -> service.cancel(ANA, theirs.id()));
        assertEquals(RequestStatus.PENDIENTE, requests.findById(theirs.id()).orElseThrow().status(),
                "acción rechazada no cambia datos");
    }

    @Test
    void laboratoristaSeesAllAndFilters() {
        service.create(ANA, cmd(1, 2));
        LoanRequest b = service.create(BETO, cmd(2, 3));
        service.approve(CARLA, b.id());

        assertEquals(2, service.search(CARLA, RequestFilter.none()).size());
        assertEquals(1, service.search(CARLA,
                new RequestFilter(RequestStatus.APROBADA, null, null, null, null)).size());
        assertEquals(1, service.search(CARLA,
                new RequestFilter(null, null, "sol.ana", null, null)).size());
    }

    @Test
    void overlappingCannotBothBeApprovedButContiguousCan() {
        LoanRequest a = service.create(ANA, cmd(1, 3));
        LoanRequest b = service.create(BETO, cmd(2, 4));   // pendiente no bloquea: se puede crear
        LoanRequest c = service.create(BETO, cmd(3, 5));

        service.approve(CARLA, a.id());
        assertThrows(PeriodConflictException.class, () -> service.approve(CARLA, b.id()));
        assertEquals(RequestStatus.APROBADA, service.approve(CARLA, c.id()).status());
        assertEquals(RequestStatus.PENDIENTE, requests.findById(b.id()).orElseThrow().status());
    }

    @Test
    void outOfServiceUnitCannotBeApprovedNorDelivered() {
        LoanRequest r = service.create(ANA, cmd(1, 3));
        LoanRequest r2 = service.create(BETO, cmd(4, 6));
        service.approve(CARLA, r2.id());
        units.save(laptop.withStatus(OperationalStatus.FUERA_DE_SERVICIO));

        assertThrows(UnitUnavailableException.class, () -> service.approve(CARLA, r.id()));
        clock.set(h(4));
        assertThrows(UnitUnavailableException.class, () -> service.deliver(CARLA, r2.id()));
    }

    @Test
    void overdueLoanBlocksNewRequestsUntilReturned() {
        LoanRequest r = service.create(ANA, cmd(1, 2));
        service.approve(CARLA, r.id());
        clock.set(h(1));
        service.deliver(CARLA, r.id());

        clock.set(h(5)); // vencido y sin devolver
        assertThrows(RequesterBlockedException.class, () -> service.create(ANA, cmd(10, 12)));

        service.registerReturn(CARLA, r.id());
        assertDoesNotThrow(() -> service.create(ANA, cmd(10, 12)));
        assertEquals(4, requests.findById(r.id()).orElseThrow().history().size(), "historial intacto");
    }

    @Test
    void invalidTransitionsAreRejected() {
        LoanRequest r = service.create(ANA, cmd(1, 3));
        assertThrows(InvalidTransitionException.class, () -> service.deliver(CARLA, r.id()));
        assertThrows(InvalidTransitionException.class, () -> service.registerReturn(CARLA, r.id()));
        service.reject(CARLA, r.id());
        assertThrows(InvalidTransitionException.class, () -> service.cancel(ANA, r.id()));
    }

    @Test
    void wrongProfileIsForbidden() {
        LoanRequest r = service.create(ANA, cmd(1, 3));
        assertThrows(ForbiddenException.class, () -> service.approve(ANA, r.id()));
        assertThrows(ForbiddenException.class, () -> service.create(CARLA, cmd(1, 3)));
        assertThrows(ForbiddenException.class, () -> service.cancel(CARLA, r.id()));
    }

    @Test
    void unknownIdsAreNotFound() {
        assertThrows(NotFoundException.class, () -> service.approve(CARLA, 999));
        assertThrows(NotFoundException.class,
                () -> service.create(ANA, new CreateLoanRequestCommand(999, h(1), h(2), null)));
    }

    @Test
    void clockIsInjected() {
        clock.set(Instant.parse("2030-01-01T00:00:00Z"));
        LoanRequest r = service.create(ANA, new CreateLoanRequestCommand(laptop.id(),
                Instant.parse("2030-01-02T00:00:00Z"), Instant.parse("2030-01-03T00:00:00Z"), null));
        assertEquals(Instant.parse("2030-01-01T00:00:00Z"), r.createdAt());
    }
}
