package edu.unit5.labloans.domain.model;

import java.util.Objects;

/** Cuenta sintética. {@code passwordHash} ya viene codificado por el PasswordEncoder (nunca texto plano). */
public record UserAccount(Long id, String username, String passwordHash, Role role) {

    public UserAccount {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(role, "role");
    }
}
