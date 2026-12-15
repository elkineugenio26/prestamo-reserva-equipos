package edu.unit5.labloans.domain.rules;

import java.time.Instant;
import java.util.Collection;

import edu.unit5.labloans.domain.exception.InvalidTransitionException;
import edu.unit5.labloans.domain.exception.PeriodConflictException;
import edu.unit5.labloans.domain.exception.RequesterBlockedException;
import edu.unit5.labloans.domain.exception.UnitUnavailableException;
import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.Availability;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.Unit;

/**
 * Decisiones del ciclo de vida de una solicitud. Funciones puras: reciben todo lo que
 * necesitan (unidad, solicitudes relacionadas, ahora) y devuelven la nueva solicitud
 * o lanzan una excepción de dominio. No guardan nada: eso lo hace el shell.
 */
public final class LoanPolicy {

    private LoanPolicy() {
    }

    /** FR-02, FR-07, FR-08. */
    public static LoanRequest create(Actor actor, Unit unit, Period period, String reason,
                                     Collection<LoanRequest> unitRequests,
                                     Collection<LoanRequest> requesterRequests, Instant now) {
        AuthorizationRules.requireRole(actor, Role.SOLICITANTE);
        if (period.start().isBefore(now)) {
            throw new ValidationException("El inicio del periodo no puede estar en el pasado");
        }
        if (EligibilityRules.isBlocked(requesterRequests, now)) {
            throw new RequesterBlockedException(
                    "Tiene un préstamo vencido sin devolver; no puede crear nuevas solicitudes");
        }
        requireAvailable(unit, period, unitRequests, null);
        return LoanRequest.newPending(unit.id(), actor.username(), period, reason, now);
    }

    /** Pendiente → Aprobada: unidad operativa, sin traslape y solicitante elegible. */
    public static LoanRequest approve(Actor actor, LoanRequest request, Unit unit,
                                      Collection<LoanRequest> unitRequests,
                                      Collection<LoanRequest> requesterRequests, Instant now) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        RequestStateMachine.ensureAllowed(request.status(), RequestAction.APROBAR);
        requireAvailable(unit, request.period(), unitRequests, request.id());
        if (EligibilityRules.isBlocked(requesterRequests, now)) {
            throw new RequesterBlockedException(
                    "El solicitante tiene un préstamo vencido sin devolver");
        }
        return request.apply(RequestAction.APROBAR, now, actor.username());
    }

    public static LoanRequest reject(Actor actor, LoanRequest request, Instant now) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return request.apply(RequestAction.RECHAZAR, now, actor.username());
    }

    /** Pendiente o Aprobada (antes de la entrega) → Cancelada, solo por su propietario. */
    public static LoanRequest cancel(Actor actor, LoanRequest request, Instant now) {
        AuthorizationRules.requireCanCancel(actor, request);
        return request.apply(RequestAction.CANCELAR, now, actor.username());
    }

    /** Aprobada → Entregada: en el inicio o durante el periodo, con la unidad operativa. */
    public static LoanRequest deliver(Actor actor, LoanRequest request, Unit unit, Instant now) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        RequestStateMachine.ensureAllowed(request.status(), RequestAction.ENTREGAR);
        if (!unit.isUsable()) {
            throw new UnitUnavailableException("No se puede entregar: la unidad está fuera de servicio o desactivada");
        }
        if (!request.period().contains(now)) {
            throw new InvalidTransitionException(
                    "La entrega solo puede registrarse en el inicio o durante el periodo aprobado");
        }
        return request.apply(RequestAction.ENTREGAR, now, actor.username());
    }

    /** Entregada → Devuelta, registrando la fecha/hora efectiva. */
    public static LoanRequest registerReturn(Actor actor, LoanRequest request, Instant now) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return request.apply(RequestAction.DEVOLVER, now, actor.username());
    }

    private static void requireAvailable(Unit unit, Period period, Collection<LoanRequest> unitRequests,
                                         Long ignoreId) {
        if (!unit.isUsable()) {
            throw new UnitUnavailableException("La unidad está fuera de servicio o desactivada");
        }
        Availability availability = AvailabilityRules.check(unit, period, unitRequests, ignoreId);
        if (!availability.available()) {
            throw new PeriodConflictException(availability.reason());
        }
    }
}
