package edu.unit5.labloans.domain.rules;

import java.util.Collection;
import java.util.Objects;

import edu.unit5.labloans.domain.model.Availability;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.Unit;

/** FR-06 / FR-07: disponibilidad de una unidad en un periodo. */
public final class AvailabilityRules {

    private AvailabilityRules() {
    }

    /**
     * @param unitRequests solicitudes de la unidad (se ignoran las de otras unidades)
     * @param ignoreId     id de la solicitud que se está evaluando (para no chocar consigo misma); puede ser null
     */
    public static Availability check(Unit unit, Period period, Collection<LoanRequest> unitRequests, Long ignoreId) {
        if (!unit.active()) {
            return Availability.no("La unidad está desactivada");
        }
        if (unit.status() == OperationalStatus.FUERA_DE_SERVICIO) {
            return Availability.no("La unidad está fuera de servicio");
        }
        boolean conflict = unitRequests.stream()
                .filter(r -> Objects.equals(r.unitId(), unit.id()))
                .filter(r -> ignoreId == null || !Objects.equals(r.id(), ignoreId))
                .anyMatch(r -> r.blocks(period));
        return conflict
                ? Availability.no("El periodo se traslapa con otra solicitud aprobada o entregada")
                : Availability.yes();
    }
}
