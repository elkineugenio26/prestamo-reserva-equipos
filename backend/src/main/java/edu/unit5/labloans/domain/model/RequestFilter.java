package edu.unit5.labloans.domain.model;

import java.time.Instant;

import edu.unit5.labloans.domain.exception.ValidationException;

/**
 * Criterios de búsqueda (todos opcionales). El rango [from, to) selecciona solicitudes cuyo
 * periodo se traslapa con él.
 */
public record RequestFilter(RequestStatus status, Long unitId, String requester, Instant from, Instant to) {

    public RequestFilter {
        requester = requester == null || requester.isBlank() ? null : requester.trim();
        if (from != null && to != null && !from.isBefore(to)) {
            throw new ValidationException("En el filtro, 'desde' debe ser anterior a 'hasta'");
        }
    }

    public static RequestFilter none() {
        return new RequestFilter(null, null, null, null, null);
    }

    /** Copia que fuerza el solicitante (el SOLICITANTE solo puede ver lo suyo). */
    public RequestFilter restrictedTo(String username) {
        return new RequestFilter(status, unitId, username, from, to);
    }

    public boolean matches(LoanRequest r) {
        return (status == null || r.status() == status)
                && (unitId == null || r.unitId() == unitId)
                && (requester == null || r.requester().equals(requester))
                && (from == null || r.period().end().isAfter(from))
                && (to == null || r.period().start().isBefore(to));
    }
}
