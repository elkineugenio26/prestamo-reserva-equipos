package edu.unit5.labloans.domain.exception;

import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.RequestStatus;

/** Transición de estado no permitida por la tabla de estados, o fuera de la ventana permitida. */
public class InvalidTransitionException extends DomainException {

    public InvalidTransitionException(RequestStatus current, RequestAction action) {
        super("INVALID_TRANSITION",
                "No se puede " + action.verb() + " una solicitud en estado " + current);
    }

    public InvalidTransitionException(String message) {
        super("INVALID_TRANSITION", message);
    }
}
