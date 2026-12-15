package edu.unit5.labloans.application;

import static edu.unit5.labloans.domain.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unit5.labloans.application.fakes.InMemoryLoanRequestRepository;
import edu.unit5.labloans.application.fakes.InMemoryUnitRepository;
import edu.unit5.labloans.domain.exception.ForbiddenException;
import edu.unit5.labloans.domain.exception.NotFoundException;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.ports.in.UnitCommand;

/** Casos de uso del catálogo con repositorios en memoria. */
class UnitCatalogServiceTest {

    private InMemoryUnitRepository units;
    private InMemoryLoanRequestRepository requests;
    private UnitCatalogService service;

    @BeforeEach
    void setUp() {
        units = new InMemoryUnitRepository();
        requests = new InMemoryLoanRequestRepository();
        service = new UnitCatalogService(units, requests);
    }

    @Test
    void laboratoristaManagesCatalog() {
        Unit u = service.create(CARLA, new UnitCommand("PRY-01", "Proyector Epson", "PROYECTOR", null));
        assertNotNull(u.id());

        Unit edited = service.update(CARLA, u.id(), new UnitCommand("PRY-01", "Proyector Epson X", "PROYECTOR", "Sala 2"));
        assertEquals("Proyector Epson X", edited.name());

        Unit broken = service.changeStatus(CARLA, u.id(), OperationalStatus.FUERA_DE_SERVICIO);
        assertEquals(OperationalStatus.FUERA_DE_SERVICIO, broken.status());

        Unit inactive = service.deactivate(CARLA, u.id());
        assertFalse(inactive.active());
        assertEquals(1, service.list(ANA).size(), "desactivar no borra");
    }

    @Test
    void solicitanteCannotManageCatalog() {
        assertThrows(ForbiddenException.class,
                () -> service.create(ANA, new UnitCommand("X", "X", "X", null)));
        Unit u = service.create(CARLA, new UnitCommand("PRY-01", "Proyector", "PROYECTOR", null));
        assertThrows(ForbiddenException.class, () -> service.deactivate(ANA, u.id()));
    }

    @Test
    void availabilityReflectsApprovedRequests() {
        Unit u = service.create(CARLA, new UnitCommand("LAP-01", "Laptop", "LAPTOP", null));
        requests.save(approved(0, u.id(), BETO, period(2, 4)).withId(null));

        assertFalse(service.availability(ANA, u.id(), h(3), h(5)).available());
        assertTrue(service.availability(ANA, u.id(), h(4), h(6)).available());
    }

    @Test
    void unknownUnitIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.get(ANA, 99));
    }
}
