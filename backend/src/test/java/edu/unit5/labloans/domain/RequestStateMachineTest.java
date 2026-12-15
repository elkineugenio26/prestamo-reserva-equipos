package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.model.RequestAction.*;
import static edu.unit5.labloans.domain.model.RequestStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import edu.unit5.labloans.domain.exception.InvalidTransitionException;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.rules.RequestStateMachine;

class RequestStateMachineTest {

    @ParameterizedTest
    @CsvSource({
        "PENDIENTE, APROBAR, APROBADA",
        "PENDIENTE, RECHAZAR, RECHAZADA",
        "PENDIENTE, CANCELAR, CANCELADA",
        "APROBADA, CANCELAR, CANCELADA",
        "APROBADA, ENTREGAR, ENTREGADA",
        "ENTREGADA, DEVOLVER, DEVUELTA"
    })
    void allowedTransitions(RequestStatus from, RequestAction action, RequestStatus to) {
        assertEquals(to, RequestStateMachine.next(from, action));
    }

    @Test
    void everyOtherTransitionIsRejected() {
        Set<String> allowed = Set.of("PENDIENTE-APROBAR", "PENDIENTE-RECHAZAR", "PENDIENTE-CANCELAR",
                "APROBADA-CANCELAR", "APROBADA-ENTREGAR", "ENTREGADA-DEVOLVER");
        int rejected = 0;
        for (RequestStatus s : RequestStatus.values()) {
            for (RequestAction a : RequestAction.values()) {
                if (!allowed.contains(s + "-" + a)) {
                    assertThrows(InvalidTransitionException.class, () -> RequestStateMachine.next(s, a),
                            s + " + " + a);
                    rejected++;
                }
            }
        }
        assertEquals(6 * 5 - 6, rejected);
    }

    @Test
    void terminalStatesAcceptNothing() {
        for (RequestStatus s : new RequestStatus[] {RECHAZADA, CANCELADA, DEVUELTA}) {
            assertTrue(s.isTerminal());
            for (RequestAction a : RequestAction.values()) {
                assertFalse(RequestStateMachine.isAllowed(s, a));
            }
        }
    }

    @Test
    void deliveredCannotBeDeliveredTwiceNorCancelled() {
        assertThrows(InvalidTransitionException.class, () -> RequestStateMachine.next(ENTREGADA, ENTREGAR));
        assertThrows(InvalidTransitionException.class, () -> RequestStateMachine.next(ENTREGADA, CANCELAR));
        assertThrows(InvalidTransitionException.class, () -> RequestStateMachine.next(APROBADA, DEVOLVER));
    }
}
