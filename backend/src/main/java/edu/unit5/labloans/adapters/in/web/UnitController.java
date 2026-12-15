package edu.unit5.labloans.adapters.in.web;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import edu.unit5.labloans.adapters.in.web.Dtos.AvailabilityResponse;
import edu.unit5.labloans.adapters.in.web.Dtos.UnitBody;
import edu.unit5.labloans.adapters.in.web.Dtos.UnitResponse;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.ports.in.UnitCatalogUseCase;
import edu.unit5.labloans.ports.in.UnitCommand;
import jakarta.validation.Valid;

/** Catálogo de unidades (FR-01, FR-06). Solo traduce HTTP ↔ caso de uso; no tiene reglas. */
@RestController
@RequestMapping("/api/units")
public class UnitController {

    private final UnitCatalogUseCase catalog;

    public UnitController(UnitCatalogUseCase catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<UnitResponse> list(Actor actor) {
        return catalog.list(actor).stream().map(UnitResponse::of).toList();
    }

    @GetMapping("/{id}")
    public UnitResponse get(Actor actor, @PathVariable long id) {
        return UnitResponse.of(catalog.get(actor, id));
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(Actor actor, @PathVariable long id,
                                             @RequestParam Instant from, @RequestParam Instant to) {
        return AvailabilityResponse.of(id, from, to, catalog.availability(actor, id, from, to));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UnitResponse create(Actor actor, @Valid @RequestBody UnitBody body) {
        return UnitResponse.of(catalog.create(actor, toCommand(body)));
    }

    @PutMapping("/{id}")
    public UnitResponse update(Actor actor, @PathVariable long id, @Valid @RequestBody UnitBody body) {
        return UnitResponse.of(catalog.update(actor, id, toCommand(body)));
    }

    @PostMapping("/{id}/out-of-service")
    public UnitResponse outOfService(Actor actor, @PathVariable long id) {
        return UnitResponse.of(catalog.changeStatus(actor, id, OperationalStatus.FUERA_DE_SERVICIO));
    }

    @PostMapping("/{id}/operational")
    public UnitResponse operational(Actor actor, @PathVariable long id) {
        return UnitResponse.of(catalog.changeStatus(actor, id, OperationalStatus.OPERATIVA));
    }

    @PostMapping("/{id}/deactivate")
    public UnitResponse deactivate(Actor actor, @PathVariable long id) {
        return UnitResponse.of(catalog.deactivate(actor, id));
    }

    private static UnitCommand toCommand(UnitBody b) {
        return new UnitCommand(b.code(), b.name(), b.type(), b.description());
    }
}
