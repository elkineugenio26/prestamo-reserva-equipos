package edu.unit5.labloans.domain.exception;

/** La unidad está desactivada o fuera de servicio. */
public class UnitUnavailableException extends DomainException {

    public UnitUnavailableException(String message) {
        super("UNIT_UNAVAILABLE", message);
    }
}
