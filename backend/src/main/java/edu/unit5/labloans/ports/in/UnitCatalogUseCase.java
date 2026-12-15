package edu.unit5.labloans.ports.in;

import java.time.Instant;
import java.util.List;

import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.Availability;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Unit;

/** FR-01 y FR-06. Las operaciones de administración requieren LABORATORISTA. */
public interface UnitCatalogUseCase {

    Unit create(Actor actor, UnitCommand command);

    Unit update(Actor actor, long unitId, UnitCommand command);

    Unit changeStatus(Actor actor, long unitId, OperationalStatus status);

    Unit deactivate(Actor actor, long unitId);

    List<Unit> list(Actor actor);

    Unit get(Actor actor, long unitId);

    Availability availability(Actor actor, long unitId, Instant from, Instant to);
}
