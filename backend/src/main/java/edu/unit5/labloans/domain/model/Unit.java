package edu.unit5.labloans.domain.model;

import java.util.Objects;

import edu.unit5.labloans.domain.exception.ValidationException;

/**
 * Unidad identificable del catálogo (una laptop concreta, un proyector concreto...).
 * Inmutable: cada cambio devuelve una nueva instancia. No se borra físicamente: se desactiva.
 */
public record Unit(Long id, String code, String name, String type, String description,
                   OperationalStatus status, boolean active) {

    public Unit {
        code = required(code, "código");
        name = required(name, "nombre");
        type = required(type, "tipo");
        description = description == null || description.isBlank() ? null : description.trim();
        Objects.requireNonNull(status, "status");
    }

    public static Unit newUnit(String code, String name, String type, String description) {
        return new Unit(null, code, name, type, description, OperationalStatus.OPERATIVA, true);
    }

    public Unit withId(Long newId) {
        return new Unit(newId, code, name, type, description, status, active);
    }

    public Unit withDetails(String newCode, String newName, String newType, String newDescription) {
        return new Unit(id, newCode, newName, newType, newDescription, status, active);
    }

    public Unit withStatus(OperationalStatus newStatus) {
        return new Unit(id, code, name, type, description, newStatus, active);
    }

    public Unit deactivate() {
        return new Unit(id, code, name, type, description, status, false);
    }

    /** Se puede reservar/aprobar/entregar solo si está activa y operativa. */
    public boolean isUsable() {
        return active && status == OperationalStatus.OPERATIVA;
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("El " + field + " de la unidad es obligatorio");
        }
        return value.trim();
    }
}
