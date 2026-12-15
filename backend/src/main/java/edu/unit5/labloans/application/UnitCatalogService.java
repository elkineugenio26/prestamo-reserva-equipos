package edu.unit5.labloans.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import edu.unit5.labloans.domain.exception.NotFoundException;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.Availability;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.domain.rules.AuthorizationRules;
import edu.unit5.labloans.domain.rules.AvailabilityRules;
import edu.unit5.labloans.ports.in.UnitCatalogUseCase;
import edu.unit5.labloans.ports.in.UnitCommand;
import edu.unit5.labloans.ports.out.LoanRequestRepository;
import edu.unit5.labloans.ports.out.UnitRepository;

/** Shell de aplicación del catálogo: lee por puertos, decide con el core, guarda por puertos. */
public class UnitCatalogService implements UnitCatalogUseCase {

    private final UnitRepository units;
    private final LoanRequestRepository requests;

    public UnitCatalogService(UnitRepository units, LoanRequestRepository requests) {
        this.units = Objects.requireNonNull(units);
        this.requests = Objects.requireNonNull(requests);
    }

    @Override
    public Unit create(Actor actor, UnitCommand c) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return units.save(Unit.newUnit(c.code(), c.name(), c.type(), c.description()));
    }

    @Override
    public Unit update(Actor actor, long unitId, UnitCommand c) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return units.save(load(unitId).withDetails(c.code(), c.name(), c.type(), c.description()));
    }

    @Override
    public Unit changeStatus(Actor actor, long unitId, OperationalStatus status) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return units.save(load(unitId).withStatus(Objects.requireNonNull(status, "status")));
    }

    @Override
    public Unit deactivate(Actor actor, long unitId) {
        AuthorizationRules.requireRole(actor, Role.LABORATORISTA);
        return units.save(load(unitId).deactivate());
    }

    @Override
    public List<Unit> list(Actor actor) {
        return units.findAll();
    }

    @Override
    public Unit get(Actor actor, long unitId) {
        return load(unitId);
    }

    @Override
    public Availability availability(Actor actor, long unitId, Instant from, Instant to) {
        Unit unit = load(unitId);
        return AvailabilityRules.check(unit, new Period(from, to), requests.findByUnitId(unitId), null);
    }

    private Unit load(long unitId) {
        return units.findById(unitId)
                .orElseThrow(() -> new NotFoundException("La unidad " + unitId + " no existe"));
    }
}
