package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.model.Period;

class PeriodTest {

    @Test
    void startMustBeBeforeEnd() {
        assertThrows(ValidationException.class, () -> new Period(h(2), h(1)));
        assertThrows(ValidationException.class, () -> new Period(h(1), h(1)));
        assertThrows(ValidationException.class, () -> new Period(null, h(1)));
    }

    @Test
    void overlappingPeriodsOverlap() {
        assertTrue(period(0, 4).overlaps(period(3, 6)));
        assertTrue(period(3, 6).overlaps(period(0, 4)));
        assertTrue(period(0, 10).overlaps(period(2, 3)), "contenido");
        assertTrue(period(0, 4).overlaps(period(0, 4)), "idéntico");
    }

    @Test
    void contiguousPeriodsDoNotOverlap() {
        assertFalse(period(0, 4).overlaps(period(4, 8)), "fin = inicio");
        assertFalse(period(4, 8).overlaps(period(0, 4)));
    }

    @Test
    void containsIncludesStartButNotEnd() {
        Period p = period(2, 4);
        assertTrue(p.contains(h(2)));
        assertTrue(p.contains(h(3)));
        assertFalse(p.contains(h(4)));
        assertFalse(p.contains(h(1)));
    }

    @Test
    void hasEndedOnlyAfterEnd() {
        Period p = period(0, 4);
        assertFalse(p.hasEndedBy(h(4)));
        assertTrue(p.hasEndedBy(h(4).plusSeconds(1)));
    }
}
