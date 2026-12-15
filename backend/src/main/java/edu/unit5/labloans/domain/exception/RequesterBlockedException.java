package edu.unit5.labloans.domain.exception;

/** El solicitante tiene un préstamo entregado, vencido y no devuelto. */
public class RequesterBlockedException extends DomainException {

    public RequesterBlockedException(String message) {
        super("REQUESTER_BLOCKED", message);
    }
}
