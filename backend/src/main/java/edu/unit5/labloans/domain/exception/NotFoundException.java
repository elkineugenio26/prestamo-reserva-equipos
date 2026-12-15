package edu.unit5.labloans.domain.exception;

/** El recurso solicitado no existe. */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super("NOT_FOUND", message);
    }
}
