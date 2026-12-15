package edu.unit5.labloans.domain.exception;

/** El periodo se traslapa con otra solicitud aprobada o entregada de la misma unidad. */
public class PeriodConflictException extends DomainException {

    public PeriodConflictException(String message) {
        super("PERIOD_CONFLICT", message);
    }
}
