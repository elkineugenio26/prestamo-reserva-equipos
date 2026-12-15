package edu.unit5.labloans.domain.rules;

import java.time.Instant;
import java.util.Collection;

import edu.unit5.labloans.domain.model.LoanRequest;

/** FR-08: un préstamo entregado, vencido y no devuelto bloquea nuevas solicitudes. */
public final class EligibilityRules {

    private EligibilityRules() {
    }

    public static boolean isBlocked(Collection<LoanRequest> requesterRequests, Instant now) {
        return requesterRequests.stream().anyMatch(r -> r.isOverdueAt(now));
    }
}
