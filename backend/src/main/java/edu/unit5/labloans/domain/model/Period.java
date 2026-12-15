package edu.unit5.labloans.domain.model;

import java.time.Instant;

import edu.unit5.labloans.domain.exception.ValidationException;

/**
 * Intervalo semiabierto [start, end). Por eso dos periodos contiguos (fin = inicio) no se traslapan.
 */
public record Period(Instant start, Instant end) {

    public Period {
        if (start == null || end == null) {
            throw new ValidationException("El periodo requiere fecha/hora de inicio y de fin");
        }
        if (!start.isBefore(end)) {
            throw new ValidationException("El inicio del periodo debe ser anterior al fin");
        }
    }

    public boolean overlaps(Period other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    /** {@code true} si {@code instant} está en el inicio o dentro del periodo. */
    public boolean contains(Instant instant) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }

    /** {@code true} si el periodo ya terminó en {@code instant}. */
    public boolean hasEndedBy(Instant instant) {
        return instant.isAfter(end);
    }
}
