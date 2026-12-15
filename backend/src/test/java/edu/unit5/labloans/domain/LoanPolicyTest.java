package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.exception.ForbiddenException;
import edu.unit5.labloans.domain.exception.InvalidTransitionException;
import edu.unit5.labloans.domain.exception.PeriodConflictException;
import edu.unit5.labloans.domain.exception.RequesterBlockedException;
import edu.unit5.labloans.domain.exception.UnitUnavailableException;
import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.rules.LoanPolicy;

class LoanPolicyTest {

    // ---- crear ----

    @Test
    void solicitanteCreatesPendingRequestOwnedByHimself() {
        LoanRequest r = LoanPolicy.create(ANA, laptop(1), period(1, 3), "clase", List.of(), List.of(), T0);
        assertEquals(RequestStatus.PENDIENTE, r.status());
        assertEquals("sol.ana", r.requester());
    }

    @Test
    void laboratoristaCannotCreate() {
        assertThrows(ForbiddenException.class,
                () -> LoanPolicy.create(CARLA, laptop(1), period(1, 3), null, List.of(), List.of(), T0));
    }

    @Test
    void cannotCreateInThePast() {
        assertThrows(ValidationException.class,
                () -> LoanPolicy.create(ANA, laptop(1), period(-2, 3), null, List.of(), List.of(), T0));
    }

    @Test
    void cannotCreateOverlappingApproved() {
        var unitRequests = List.of(approved(9, 1, BETO, period(2, 6)));
        assertThrows(PeriodConflictException.class,
                () -> LoanPolicy.create(ANA, laptop(1), period(1, 3), null, unitRequests, List.of(), T0));
        assertDoesNotThrow(
                () -> LoanPolicy.create(ANA, laptop(1), period(6, 8), null, unitRequests, List.of(), T0));
    }

    @Test
    void cannotCreateOnOutOfServiceUnit() {
        var broken = laptop(1).withStatus(OperationalStatus.FUERA_DE_SERVICIO);
        assertThrows(UnitUnavailableException.class,
                () -> LoanPolicy.create(ANA, broken, period(1, 3), null, List.of(), List.of(), T0));
    }

    @Test
    void blockedRequesterCannotCreate() {
        var mine = List.of(delivered(9, 2, ANA, period(-10, -5)));
        assertThrows(RequesterBlockedException.class,
                () -> LoanPolicy.create(ANA, laptop(1), period(1, 3), null, List.of(), mine, T0));
    }

    // ---- aprobar / rechazar ----

    @Test
    void approveChecksOverlapIgnoringItself() {
        LoanRequest r = pending(1, 1, ANA, period(1, 3));
        LoanRequest ok = LoanPolicy.approve(CARLA, r, laptop(1), List.of(r), List.of(r), T0);
        assertEquals(RequestStatus.APROBADA, ok.status());
    }

    @Test
    void twoOverlappingRequestsCannotBothBeApproved() {
        LoanRequest a = approved(1, 1, ANA, period(1, 3));
        LoanRequest b = pending(2, 1, BETO, period(2, 4));
        assertThrows(PeriodConflictException.class,
                () -> LoanPolicy.approve(CARLA, b, laptop(1), List.of(a, b), List.of(b), T0));
    }

    @Test
    void contiguousRequestsCanBothBeApproved() {
        LoanRequest a = approved(1, 1, ANA, period(1, 3));
        LoanRequest b = pending(2, 1, BETO, period(3, 5));
        assertEquals(RequestStatus.APROBADA,
                LoanPolicy.approve(CARLA, b, laptop(1), List.of(a, b), List.of(b), T0).status());
    }

    @Test
    void approveRejectedOnOutOfServiceUnit() {
        LoanRequest r = pending(1, 1, ANA, period(1, 3));
        var broken = laptop(1).withStatus(OperationalStatus.FUERA_DE_SERVICIO);
        assertThrows(UnitUnavailableException.class,
                () -> LoanPolicy.approve(CARLA, r, broken, List.of(r), List.of(r), T0));
    }

    @Test
    void approveRejectedWhenRequesterBlocked() {
        LoanRequest r = pending(1, 1, ANA, period(10, 12));
        var mine = List.of(r, delivered(9, 2, ANA, period(0, 2)));
        assertThrows(RequesterBlockedException.class,
                () -> LoanPolicy.approve(CARLA, r, laptop(1), List.of(r), mine, h(5)));
    }

    @Test
    void onlyLaboratoristaDecides() {
        LoanRequest r = pending(1, 1, ANA, period(1, 3));
        assertThrows(ForbiddenException.class,
                () -> LoanPolicy.approve(ANA, r, laptop(1), List.of(r), List.of(r), T0));
        assertThrows(ForbiddenException.class, () -> LoanPolicy.reject(ANA, r, T0));
    }

    @Test
    void cannotApproveTwice() {
        LoanRequest r = approved(1, 1, ANA, period(1, 3));
        assertThrows(InvalidTransitionException.class,
                () -> LoanPolicy.approve(CARLA, r, laptop(1), List.of(r), List.of(r), T0));
    }

    // ---- cancelar ----

    @Test
    void ownerCancelsPendingOrApproved() {
        assertEquals(RequestStatus.CANCELADA,
                LoanPolicy.cancel(ANA, pending(1, 1, ANA, period(1, 3)), T0).status());
        assertEquals(RequestStatus.CANCELADA,
                LoanPolicy.cancel(ANA, approved(1, 1, ANA, period(1, 3)), T0).status());
    }

    @Test
    void cannotCancelOthersNorAsLaboratorista() {
        LoanRequest r = pending(1, 1, ANA, period(1, 3));
        assertThrows(ForbiddenException.class, () -> LoanPolicy.cancel(BETO, r, T0));
        assertThrows(ForbiddenException.class, () -> LoanPolicy.cancel(CARLA, r, T0));
    }

    @Test
    void cannotCancelAfterDelivery() {
        assertThrows(InvalidTransitionException.class,
                () -> LoanPolicy.cancel(ANA, delivered(1, 1, ANA, period(1, 3)), h(2)));
    }

    // ---- entregar / devolver ----

    @Test
    void deliverOnlyWithinPeriod() {
        LoanRequest r = approved(1, 1, ANA, period(1, 3));
        assertThrows(InvalidTransitionException.class, () -> LoanPolicy.deliver(CARLA, r, laptop(1), h(0)));
        assertThrows(InvalidTransitionException.class, () -> LoanPolicy.deliver(CARLA, r, laptop(1), h(3)));
        assertEquals(RequestStatus.ENTREGADA, LoanPolicy.deliver(CARLA, r, laptop(1), h(1)).status());
    }

    @Test
    void cannotDeliverOutOfServiceUnit() {
        LoanRequest r = approved(1, 1, ANA, period(1, 3));
        var broken = laptop(1).withStatus(OperationalStatus.FUERA_DE_SERVICIO);
        assertThrows(UnitUnavailableException.class, () -> LoanPolicy.deliver(CARLA, r, broken, h(1)));
    }

    @Test
    void cannotDeliverPendingNorDeliverTwice() {
        assertThrows(InvalidTransitionException.class,
                () -> LoanPolicy.deliver(CARLA, pending(1, 1, ANA, period(1, 3)), laptop(1), h(1)));
        assertThrows(InvalidTransitionException.class,
                () -> LoanPolicy.deliver(CARLA, delivered(1, 1, ANA, period(1, 3)), laptop(1), h(2)));
    }

    @Test
    void returnOnlyAfterDelivery() {
        assertThrows(InvalidTransitionException.class,
                () -> LoanPolicy.registerReturn(CARLA, approved(1, 1, ANA, period(1, 3)), h(2)));
        LoanRequest returned = LoanPolicy.registerReturn(CARLA, delivered(1, 1, ANA, period(1, 3)), h(9));
        assertEquals(RequestStatus.DEVUELTA, returned.status());
        assertEquals(h(9), returned.returnedAt());
    }
}
