package edu.unit5.labloans.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.exception.ValidationException;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Unit;

class UnitTest {

    @Test
    void newUnitIsActiveAndOperational() {
        Unit u = Unit.newUnit(" LAP-01 ", "Laptop", "LAPTOP", " ");
        assertEquals("LAP-01", u.code());
        assertNull(u.description());
        assertTrue(u.isUsable());
    }

    @Test
    void requiredFields() {
        assertThrows(ValidationException.class, () -> Unit.newUnit("", "Laptop", "LAPTOP", null));
        assertThrows(ValidationException.class, () -> Unit.newUnit("LAP-01", null, "LAPTOP", null));
        assertThrows(ValidationException.class, () -> Unit.newUnit("LAP-01", "Laptop", " ", null));
    }

    @Test
    void outOfServiceOrDeactivatedIsNotUsable() {
        Unit u = Unit.newUnit("LAP-01", "Laptop", "LAPTOP", null);
        assertFalse(u.withStatus(OperationalStatus.FUERA_DE_SERVICIO).isUsable());
        assertFalse(u.deactivate().isUsable());
        assertTrue(u.withStatus(OperationalStatus.FUERA_DE_SERVICIO)
                .withStatus(OperationalStatus.OPERATIVA).isUsable());
    }
}
