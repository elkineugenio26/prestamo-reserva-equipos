package edu.unit5.labloans.domain;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import edu.unit5.labloans.domain.exception.ForbiddenException;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.rules.AuthorizationRules;

class AuthorizationRulesTest {

    @Test
    void ownerAndLaboratoristaCanView() {
        var r = pending(1, 1, ANA, period(1, 2));
        assertTrue(AuthorizationRules.canView(ANA, r));
        assertTrue(AuthorizationRules.canView(CARLA, r));
        assertFalse(AuthorizationRules.canView(BETO, r));
        assertThrows(ForbiddenException.class, () -> AuthorizationRules.requireCanView(BETO, r));
    }

    @Test
    void filterRestrictedToOwnerOverridesClientValue() {
        var filter = new RequestFilter(null, null, "sol.beto", null, null).restrictedTo("sol.ana");
        assertTrue(filter.matches(pending(1, 1, ANA, period(1, 2))));
        assertFalse(filter.matches(pending(2, 1, BETO, period(1, 2))));
    }

    @Test
    void filterByStatusUnitAndDateRange() {
        var r = pending(1, 7, ANA, period(10, 12));
        assertTrue(new RequestFilter(RequestStatus.PENDIENTE, 7L, null, h(11), h(20)).matches(r));
        assertFalse(new RequestFilter(RequestStatus.APROBADA, null, null, null, null).matches(r));
        assertFalse(new RequestFilter(null, 8L, null, null, null).matches(r));
        assertFalse(new RequestFilter(null, null, null, h(12), h(20)).matches(r), "solo toca el extremo");
    }
}
