package edu.unit5.labloans.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.rules.RequestStateMachine;

/**
 * Solicitud de préstamo/reserva. Inmutable: {@link #apply} devuelve una copia con el nuevo
 * estado, su marca de tiempo y una entrada más en el historial.
 */
public record LoanRequest(Long id, long unitId, String requester, Period period, String reason,
                          RequestStatus status, Instant createdAt, Instant decidedAt,
                          Instant cancelledAt, Instant deliveredAt, Instant returnedAt,
                          List<StatusChange> history) {

    public static final int MAX_REASON_LENGTH = 500;

    public LoanRequest {
        if (requester == null || requester.isBlank()) {
            throw new ValidationException("La solicitud requiere un solicitante");
        }
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        reason = reason == null || reason.isBlank() ? null : reason.trim();
        if (reason != null && reason.length() > MAX_REASON_LENGTH) {
            throw new ValidationException("El motivo no puede superar " + MAX_REASON_LENGTH + " caracteres");
        }
        history = List.copyOf(history == null ? List.of() : history);
    }

    public static LoanRequest newPending(long unitId, String requester, Period period, String reason, Instant now) {
        return new LoanRequest(null, unitId, requester, period, reason, RequestStatus.PENDIENTE, now,
                null, null, null, null,
                List.of(new StatusChange(null, RequestStatus.PENDIENTE, now, requester)));
    }

    public LoanRequest withId(Long newId) {
        return new LoanRequest(newId, unitId, requester, period, reason, status, createdAt, decidedAt,
                cancelledAt, deliveredAt, returnedAt, history);
    }

    /** Aplica una acción validando la tabla de estados. Lanza InvalidTransitionException si no procede. */
    public LoanRequest apply(RequestAction action, Instant now, String actor) {
        RequestStatus next = RequestStateMachine.next(status, action);
        List<StatusChange> newHistory = new ArrayList<>(history);
        newHistory.add(new StatusChange(status, next, now, actor));
        return new LoanRequest(id, unitId, requester, period, reason, next, createdAt,
                action == RequestAction.APROBAR || action == RequestAction.RECHAZAR ? now : decidedAt,
                action == RequestAction.CANCELAR ? now : cancelledAt,
                action == RequestAction.ENTREGAR ? now : deliveredAt,
                action == RequestAction.DEVOLVER ? now : returnedAt,
                newHistory);
    }

    public boolean isOwnedBy(String username) {
        return requester.equals(username);
    }

    /** Ocupa la unidad durante {@code other}: aprobada o entregada y con periodo traslapado. */
    public boolean blocks(Period other) {
        return status.blocksAvailability() && period.overlaps(other);
    }

    /** Préstamo entregado, no devuelto y con el periodo ya terminado en {@code now}. */
    public boolean isOverdueAt(Instant now) {
        return status == RequestStatus.ENTREGADA && period.hasEndedBy(now);
    }
}
