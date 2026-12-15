package edu.unit5.labloans.adapters.in.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import edu.unit5.labloans.adapters.in.web.Dtos.CreateRequestBody;
import edu.unit5.labloans.adapters.in.web.Dtos.LoanRequestResponse;
import edu.unit5.labloans.adapters.in.web.Dtos.StatusChangeResponse;
import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.ports.in.CreateLoanRequestCommand;
import edu.unit5.labloans.ports.in.LoanRequestUseCase;
import edu.unit5.labloans.ports.in.UnitCatalogUseCase;
import jakarta.validation.Valid;

/**
 * Solicitudes (FR-02 a FR-05, FR-09). El {@link Actor} llega de la sesión; el controlador
 * nunca lee un usuario del cuerpo ni de la URL.
 */
@RestController
@RequestMapping("/api/requests")
public class LoanRequestController {

    private final LoanRequestUseCase requests;
    private final UnitCatalogUseCase catalog;

    public LoanRequestController(LoanRequestUseCase requests, UnitCatalogUseCase catalog) {
        this.requests = requests;
        this.catalog = catalog;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanRequestResponse create(Actor actor, @Valid @RequestBody CreateRequestBody body) {
        LoanRequest created = requests.create(actor,
                new CreateLoanRequestCommand(body.unitId(), body.startAt(), body.endAt(), body.reason()));
        return toResponse(actor, created);
    }

    /** SOLICITANTE: solo las propias (el filtro requester se ignora). LABORATORISTA: todas. */
    @GetMapping
    public List<LoanRequestResponse> search(Actor actor,
                                            @RequestParam(required = false) RequestStatus status,
                                            @RequestParam(required = false) Long unitId,
                                            @RequestParam(required = false) String requester,
                                            @RequestParam(required = false) Instant from,
                                            @RequestParam(required = false) Instant to) {
        List<LoanRequest> found = requests.search(actor, new RequestFilter(status, unitId, requester, from, to));
        Map<Long, String> names = unitNames(actor);
        return found.stream().map(r -> LoanRequestResponse.of(r, names)).toList();
    }

    @GetMapping("/{id}")
    public LoanRequestResponse get(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.get(actor, id));
    }

    @GetMapping("/{id}/history")
    public List<StatusChangeResponse> history(Actor actor, @PathVariable long id) {
        return requests.get(actor, id).history().stream().map(StatusChangeResponse::of).toList();
    }

    @PostMapping("/{id}/approve")
    public LoanRequestResponse approve(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.approve(actor, id));
    }

    @PostMapping("/{id}/reject")
    public LoanRequestResponse reject(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.reject(actor, id));
    }

    @PostMapping("/{id}/cancel")
    public LoanRequestResponse cancel(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.cancel(actor, id));
    }

    @PostMapping("/{id}/deliver")
    public LoanRequestResponse deliver(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.deliver(actor, id));
    }

    @PostMapping("/{id}/return")
    public LoanRequestResponse registerReturn(Actor actor, @PathVariable long id) {
        return toResponse(actor, requests.registerReturn(actor, id));
    }

    private LoanRequestResponse toResponse(Actor actor, LoanRequest r) {
        return LoanRequestResponse.of(r, Map.of(r.unitId(), catalog.get(actor, r.unitId()).name()));
    }

    private Map<Long, String> unitNames(Actor actor) {
        return catalog.list(actor).stream().collect(Collectors.toMap(Unit::id, Unit::name));
    }
}
