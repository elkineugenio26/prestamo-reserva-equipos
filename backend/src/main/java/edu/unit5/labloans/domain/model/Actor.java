package edu.unit5.labloans.domain.model;

import java.util.Objects;

/**
 * Usuario autenticado que ejecuta una acción. Lo construye el shell a partir de la sesión
 * de Spring Security; nunca a partir de datos enviados por el cliente.
 */
public record Actor(String username, Role role) {

    public Actor {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(role, "role");
    }

    public boolean is(Role expected) {
        return role == expected;
    }
}
