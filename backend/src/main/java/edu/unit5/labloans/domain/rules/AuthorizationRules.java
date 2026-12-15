package edu.unit5.labloans.domain.rules;

import edu.unit5.labloans.domain.exception.ForbiddenException;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.Role;

/**
 * Autorización por perfil y propiedad, como reglas puras. Spring Security protege además
 * las rutas; esto es defensa en profundidad y se prueba sin framework.
 */
public final class AuthorizationRules {

    private AuthorizationRules() {
    }

    public static void requireRole(Actor actor, Role role) {
        if (!actor.is(role)) {
            throw new ForbiddenException("Esta acción requiere el perfil " + role);
        }
    }

    /** LABORATORISTA ve todas; SOLICITANTE solo las propias. */
    public static boolean canView(Actor actor, LoanRequest request) {
        return actor.is(Role.LABORATORISTA) || request.isOwnedBy(actor.username());
    }

    public static void requireCanView(Actor actor, LoanRequest request) {
        if (!canView(actor, request)) {
            throw new ForbiddenException("No puede consultar solicitudes de otra cuenta");
        }
    }

    /** Solo el SOLICITANTE propietario cancela; el LABORATORISTA no cancela en su nombre. */
    public static void requireCanCancel(Actor actor, LoanRequest request) {
        requireRole(actor, Role.SOLICITANTE);
        if (!request.isOwnedBy(actor.username())) {
            throw new ForbiddenException("No puede cancelar solicitudes de otra cuenta");
        }
    }
}
