package edu.unit5.labloans.domain;

import java.time.Duration;
import java.time.Instant;

import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.Unit;

/** Datos sintéticos y fechas fijas para pruebas deterministas (sin reloj del sistema). */
public final class Fixtures {

    public static final Instant T0 = Instant.parse("2026-03-02T08:00:00Z");
    public static final Actor ANA = new Actor("sol.ana", Role.SOLICITANTE);
    public static final Actor BETO = new Actor("sol.beto", Role.SOLICITANTE);
    public static final Actor CARLA = new Actor("lab.carla", Role.LABORATORISTA);

    private Fixtures() {
    }

    /** T0 + n horas. */
    public static Instant h(long hours) {
        return T0.plus(Duration.ofHours(hours));
    }

    public static Period period(long fromHour, long toHour) {
        return new Period(h(fromHour), h(toHour));
    }

    public static Unit laptop(long id) {
        return Unit.newUnit("LAP-" + id, "Laptop " + id, "LAPTOP", null).withId(id);
    }

    public static LoanRequest pending(long id, long unitId, Actor owner, Period p) {
        return LoanRequest.newPending(unitId, owner.username(), p, null, T0).withId(id);
    }

    public static LoanRequest approved(long id, long unitId, Actor owner, Period p) {
        return pending(id, unitId, owner, p).apply(RequestAction.APROBAR, T0, CARLA.username());
    }

    public static LoanRequest delivered(long id, long unitId, Actor owner, Period p) {
        return approved(id, unitId, owner, p).apply(RequestAction.ENTREGAR, p.start(), CARLA.username());
    }
}
