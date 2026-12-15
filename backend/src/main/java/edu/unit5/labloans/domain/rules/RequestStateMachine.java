package edu.unit5.labloans.domain.rules;

import static edu.unit5.labloans.domain.model.RequestAction.*;
import static edu.unit5.labloans.domain.model.RequestStatus.*;

import java.util.Map;

import edu.unit5.labloans.domain.exception.InvalidTransitionException;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.RequestStatus;

/** Tabla de estados del requisito. Cualquier transición no listada es inválida. */
public final class RequestStateMachine {

    private static final Map<RequestStatus, Map<RequestAction, RequestStatus>> TRANSITIONS = Map.of(
            PENDIENTE, Map.of(APROBAR, APROBADA, RECHAZAR, RECHAZADA, CANCELAR, CANCELADA),
            APROBADA, Map.of(CANCELAR, CANCELADA, ENTREGAR, ENTREGADA),
            ENTREGADA, Map.of(DEVOLVER, DEVUELTA));

    private RequestStateMachine() {
    }

    public static boolean isAllowed(RequestStatus current, RequestAction action) {
        return TRANSITIONS.getOrDefault(current, Map.of()).containsKey(action);
    }

    public static RequestStatus next(RequestStatus current, RequestAction action) {
        RequestStatus next = TRANSITIONS.getOrDefault(current, Map.of()).get(action);
        if (next == null) {
            throw new InvalidTransitionException(current, action);
        }
        return next;
    }

    public static void ensureAllowed(RequestStatus current, RequestAction action) {
        next(current, action);
    }
}
