package edu.unit5.labloans.ports.in;

import java.time.Instant;

/** Sin userId a propósito: el propietario sale del {@code Actor} autenticado. */
public record CreateLoanRequestCommand(long unitId, Instant startAt, Instant endAt, String reason) {
}
