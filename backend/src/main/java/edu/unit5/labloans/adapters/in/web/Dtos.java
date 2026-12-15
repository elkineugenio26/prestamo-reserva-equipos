package edu.unit5.labloans.adapters.in.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import edu.unit5.labloans.domain.model.Availability;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.StatusChange;
import edu.unit5.labloans.domain.model.Unit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Objetos JSON de entrada y salida de la API (contrato: docs/PLAN-EQUIPO.md, sección 4). */
final class Dtos {

    private Dtos() {
    }

    // ---------- entrada ----------

    record UnitBody(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 60) String type,
            @Size(max = 500) String description) {
    }

    /** Sin userId/requester: el propietario sale de la sesión. Campos extra del cliente se ignoran. */
    record CreateRequestBody(
            @NotNull Long unitId,
            @NotNull Instant startAt,
            @NotNull Instant endAt,
            @Size(max = 500) String reason) {
    }

    // ---------- salida ----------

    record UnitResponse(Long id, String code, String name, String type, String description,
                        OperationalStatus status, boolean active) {
        static UnitResponse of(Unit u) {
            return new UnitResponse(u.id(), u.code(), u.name(), u.type(), u.description(), u.status(), u.active());
        }
    }

    record AvailabilityResponse(long unitId, Instant from, Instant to, boolean available, String reason) {
        static AvailabilityResponse of(long unitId, Instant from, Instant to, Availability a) {
            return new AvailabilityResponse(unitId, from, to, a.available(), a.reason());
        }
    }

    record StatusChangeResponse(RequestStatus from, RequestStatus to, Instant at, String by) {
        static StatusChangeResponse of(StatusChange c) {
            return new StatusChangeResponse(c.from(), c.to(), c.at(), c.by());
        }
    }

    record LoanRequestResponse(Long id, long unitId, String unitName, String requester,
                               Instant startAt, Instant endAt, String reason, RequestStatus status,
                               Instant createdAt, Instant decidedAt, Instant cancelledAt,
                               Instant deliveredAt, Instant returnedAt,
                               List<StatusChangeResponse> history) {

        static LoanRequestResponse of(LoanRequest r, Map<Long, String> unitNames) {
            return new LoanRequestResponse(r.id(), r.unitId(), unitNames.get(r.unitId()), r.requester(),
                    r.period().start(), r.period().end(), r.reason(), r.status(),
                    r.createdAt(), r.decidedAt(), r.cancelledAt(), r.deliveredAt(), r.returnedAt(),
                    r.history().stream().map(StatusChangeResponse::of).toList());
        }
    }

    record ErrorResponse(String code, String message) {
    }
}
