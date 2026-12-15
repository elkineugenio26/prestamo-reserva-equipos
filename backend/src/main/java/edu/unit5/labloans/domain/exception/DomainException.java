package edu.unit5.labloans.domain.exception;

/**
 * Base de los errores de negocio. El {@code code} es estable y lo usa el adaptador web
 * para elegir el código HTTP (VALIDATION→400, NOT_FOUND→404, FORBIDDEN→403, resto→409).
 */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
