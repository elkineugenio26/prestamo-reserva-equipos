package edu.unit5.labloans.domain.exception;

/** Datos de entrada inválidos (p. ej. inicio no anterior al fin). */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super("VALIDATION", message);
    }
}
