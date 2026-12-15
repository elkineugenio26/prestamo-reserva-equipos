package edu.unit5.labloans.ports.in;

import java.util.List;

import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestFilter;

/** FR-02 a FR-05, FR-08 y FR-09. El historial viaja en {@link LoanRequest#history()}. */
public interface LoanRequestUseCase {

    LoanRequest create(Actor actor, CreateLoanRequestCommand command);

    LoanRequest approve(Actor actor, long requestId);

    LoanRequest reject(Actor actor, long requestId);

    LoanRequest cancel(Actor actor, long requestId);

    LoanRequest deliver(Actor actor, long requestId);

    LoanRequest registerReturn(Actor actor, long requestId);

    /** SOLICITANTE: solo propia (si no, ForbiddenException). LABORATORISTA: cualquiera. */
    LoanRequest get(Actor actor, long requestId);

    /** SOLICITANTE: se fuerza {@code requester} a su usuario. LABORATORISTA: todas. */
    List<LoanRequest> search(Actor actor, RequestFilter filter);
}
