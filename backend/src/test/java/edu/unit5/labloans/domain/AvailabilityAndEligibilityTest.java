package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.RequestAction;
import edu.unit5.labloans.domain.rules.AvailabilityRules;
import edu.unit5.labloans.domain.rules.EligibilityRules;

class AvailabilityAndEligibilityTest {

    @Test
    void freeUnitIsAvailable() {
        assertTrue(AvailabilityRules.check(laptop(1), period(0, 2), List.of(), null).available());
    }

    @Test
    void pendingRequestsDoNotBlock() {
        var others = List.of(pending(10, 1, BETO, period(0, 4)));
        assertTrue(AvailabilityRules.check(laptop(1), period(1, 2), others, null).available());
    }

    @Test
    void approvedOverlapBlocksButContiguousDoesNot() {
        var others = List.of(approved(10, 1, BETO, period(0, 4)));
        assertFalse(AvailabilityRules.check(laptop(1), period(3, 5), others, null).available());
        assertTrue(AvailabilityRules.check(laptop(1), period(4, 6), others, null).available());
    }

    @Test
    void requestsOfOtherUnitsAndItselfAreIgnored() {
        var others = List.of(approved(10, 2, BETO, period(0, 4)), approved(11, 1, ANA, period(0, 4)));
        assertTrue(AvailabilityRules.check(laptop(1), period(0, 4), others, 11L).available());
    }

    @Test
    void outOfServiceOrInactiveUnitIsUnavailable() {
        var outOfService = laptop(1).withStatus(OperationalStatus.FUERA_DE_SERVICIO);
        assertFalse(AvailabilityRules.check(outOfService, period(0, 2), List.of(), null).available());
        assertFalse(AvailabilityRules.check(laptop(1).deactivate(), period(0, 2), List.of(), null).available());
    }

    @Test
    void overdueDeliveredLoanBlocksRequester() {
        var mine = List.of(delivered(1, 1, ANA, period(0, 4)));
        assertFalse(EligibilityRules.isBlocked(mine, h(4)), "aún no vence");
        assertTrue(EligibilityRules.isBlocked(mine, h(5)), "vencido y sin devolver");
    }

    @Test
    void returningRemovesTheBlock() {
        var returned = delivered(1, 1, ANA, period(0, 4)).apply(RequestAction.DEVOLVER, h(6), "lab.carla");
        assertFalse(EligibilityRules.isBlocked(List.of(returned), h(7)));
        assertEquals(4, returned.history().size(), "el historial se conserva");
    }
}
