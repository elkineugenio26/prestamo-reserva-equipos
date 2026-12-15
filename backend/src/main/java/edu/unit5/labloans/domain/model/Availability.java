package edu.unit5.labloans.domain.model;

/** Resultado de consultar si una unidad puede usarse en un periodo. */
public record Availability(boolean available, String reason) {

    public static Availability yes() {
        return new Availability(true, null);
    }

    public static Availability no(String reason) {
        return new Availability(false, reason);
    }
}
