package edu.unit5.labloans.domain.exception;

/** El usuario autenticado no tiene permiso sobre la acción o el recurso. */
public class ForbiddenException extends DomainException {

    public ForbiddenException(String message) {
        super("FORBIDDEN", message);
    }
}
