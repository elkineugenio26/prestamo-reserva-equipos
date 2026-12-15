package edu.unit5.labloans.domain.model;

public enum RequestStatus {
    PENDIENTE,
    APROBADA,
    RECHAZADA,
    CANCELADA,
    ENTREGADA,
    DEVUELTA;

    /** Rechazada, Cancelada y Devuelta no admiten más transiciones. */
    public boolean isTerminal() {
        return this == RECHAZADA || this == CANCELADA || this == DEVUELTA;
    }

    /** Solo una aprobada o una entregada sin devolver ocupan la unidad. */
    public boolean blocksAvailability() {
        return this == APROBADA || this == ENTREGADA;
    }
}
