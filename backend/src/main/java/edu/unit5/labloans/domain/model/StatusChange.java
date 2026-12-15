package edu.unit5.labloans.domain.model;

import java.time.Instant;
import java.util.Objects;

/** Entrada del historial (FR-09). {@code from} es null en la creación. */
public record StatusChange(RequestStatus from, RequestStatus to, Instant at, String by) {

    public StatusChange {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(by, "by");
    }
}
