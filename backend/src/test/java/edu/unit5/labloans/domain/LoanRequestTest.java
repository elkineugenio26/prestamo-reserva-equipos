package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.RequestStatus;

class LoanRequestTest {

    @Test
    void newRequestIsPendingWithInitialHistory() {
        LoanRequest r = LoanRequest.newPending(1, "sol.ana", period(1, 2), "  práctica  ", T0);
        assertEquals(RequestStatus.PENDIENTE, r.status());
        assertEquals("práctica", r.reason());
        assertEquals(1, r.history().size());
        assertNull(r.history().get(0).from());
    }

    @Test
    void applyRecordsTimestampsAndHistory() {
        LoanRequest r = pending(1, 1, ANA, period(1, 5))
                .apply(RequestAction.APROBAR, h(0), "lab.carla")
                .apply(RequestAction.ENTREGAR, h(1), "lab.carla")
                .apply(RequestAction.DEVOLVER, h(6), "lab.carla");

        assertEquals(RequestStatus.DEVUELTA, r.status());
        assertEquals(h(0), r.decidedAt());
        assertEquals(h(1), r.deliveredAt());
        assertEquals(h(6), r.returnedAt());
        assertNull(r.cancelledAt());
        assertEquals(4, r.history().size());
        assertEquals(RequestStatus.ENTREGADA, r.history().get(3).from());
        assertEquals(RequestStatus.DEVUELTA, r.history().get(3).to());
    }

    @Test
    void applyDoesNotMutateOriginal() {
        LoanRequest original = pending(1, 1, ANA, period(1, 2));
        original.apply(RequestAction.CANCELAR, h(0), "sol.ana");
        assertEquals(RequestStatus.PENDIENTE, original.status());
        assertEquals(1, original.history().size());
    }

    @Test
    void onlyApprovedOrDeliveredBlock() {
        assertFalse(pending(1, 1, ANA, period(0, 4)).blocks(period(1, 2)));
        assertTrue(approved(1, 1, ANA, period(0, 4)).blocks(period(1, 2)));
        assertTrue(delivered(1, 1, ANA, period(0, 4)).blocks(period(1, 2)));
        LoanRequest returned = delivered(1, 1, ANA, period(0, 4)).apply(RequestAction.DEVOLVER, h(3), "lab.carla");
        assertFalse(returned.blocks(period(1, 2)), "devuelto deja de bloquear");
    }

    @Test
    void overdueOnlyWhenDeliveredAndPastEnd() {
        assertTrue(delivered(1, 1, ANA, period(0, 4)).isOverdueAt(h(5)));
        assertFalse(delivered(1, 1, ANA, period(0, 4)).isOverdueAt(h(4)));
        assertFalse(approved(1, 1, ANA, period(0, 4)).isOverdueAt(h(5)));
    }

    @Test
    void reasonTooLongIsRejected() {
        String longReason = "x".repeat(LoanRequest.MAX_REASON_LENGTH + 1);
        assertThrows(ValidationException.class,
                () -> LoanRequest.newPending(1, "sol.ana", period(1, 2), longReason, T0));
    }
}
