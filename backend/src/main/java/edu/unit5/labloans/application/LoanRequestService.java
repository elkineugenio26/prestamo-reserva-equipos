package edu.unit5.labloans.application;

import java.util.List;
import java.util.Objects;

import edu.unit5.labloans.domain.exception.NotFoundException;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.domain.rules.AuthorizationRules;
import edu.unit5.labloans.domain.rules.LoanPolicy;
import edu.unit5.labloans.ports.in.CreateLoanRequestCommand;
import edu.unit5.labloans.ports.in.LoanRequestUseCase;
import edu.unit5.labloans.ports.out.ClockPort;
import edu.unit5.labloans.ports.out.LoanRequestRepository;
import edu.unit5.labloans.ports.out.UnitRepository;

/**
 * Coordina el ciclo de vida de las solicitudes. Patrón en cada método:
 * 1) cargar datos por puertos, 2) decidir con {@link LoanPolicy} (core puro), 3) guardar.
 * La transacción la pone el shell (ver config.UseCaseConfig).
 */
public class LoanRequestService implements LoanRequestUseCase {

    private final LoanRequestRepository requests;
    private final UnitRepository units;
    private final ClockPort clock;

    public LoanRequestService(LoanRequestRepository requests, UnitRepository units, ClockPort clock) {
        this.requests = Objects.requireNonNull(requests);
        this.units = Objects.requireNonNull(units);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public LoanRequest create(Actor actor, CreateLoanRequestCommand c) {
        AuthorizationRules.requireRole(actor, Role.SOLICITANTE);
        Period period = new Period(c.startAt(), c.endAt());
        Unit unit = loadUnit(c.unitId());
        LoanRequest created = LoanPolicy.create(actor, unit, period, c.reason(),
                requests.findByUnitId(unit.id()), requests.findByRequester(actor.username()), clock.now());
        return requests.save(created);
    }

    @Override
    public LoanRequest approve(Actor actor, long requestId) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        LoanRequest r = load(requestId);
        Unit unit = loadUnit(r.unitId());
        return requests.save(LoanPolicy.approve(actor, r, unit,
                requests.findByUnitId(r.unitId()), requests.findByRequester(r.requester()), clock.now()));
    }

    @Override
    public LoanRequest reject(Actor actor, long requestId) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return requests.save(LoanPolicy.reject(actor, load(requestId), clock.now()));
    }

    @Override
    public LoanRequest cancel(Actor actor, long requestId) {
        AuthorizationRules.requireRole(actor, Role.SOLICITANTE);
        return requests.save(LoanPolicy.cancel(actor, load(requestId), clock.now()));
    }

    @Override
    public LoanRequest deliver(Actor actor, long requestId) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        LoanRequest r = load(requestId);
        return requests.save(LoanPolicy.deliver(actor, r, loadUnit(r.unitId()), clock.now()));
    }

    @Override
    public LoanRequest registerReturn(Actor actor, long requestId) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return requests.save(LoanPolicy.registerReturn(actor, load(requestId), clock.now()));
    }

    @Override
    public LoanRequest get(Actor actor, long requestId) {
        LoanRequest r = load(requestId);
        AuthorizationRules.requireCanView(actor, r);
        return r;
    }

    @Override
    public List<LoanRequest> search(Actor actor, RequestFilter filter) {
        RequestFilter f = filter == null ? RequestFilter.none() : filter;
        if (!actor.is(Role.LABORATORISTA)) {
            f = f.restrictedTo(actor.username());
        }
        return requests.search(f);
    }

    private LoanRequest load(long id) {
        return requests.findById(id)
                .orElseThrow(() -> new NotFoundException("La solicitud " + id + " no existe"));
    }

    private Unit loadUnit(long id) {
        return units.findById(id)
                .orElseThrow(() -> new NotFoundException("La unidad " + id + " no existe"));
    }
}
