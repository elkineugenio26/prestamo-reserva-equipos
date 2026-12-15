package edu.unit5.labloans.adapters.in.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import edu.unit5.labloans.domain.model.Actor;
import edu.unit5.labloans.domain.model.Role;

/** Traduce entre los perfiles del dominio y las authorities de Spring ("ROLE_X"). */
public final class SecurityRoles {

    private static final String PREFIX = "ROLE_";

    private SecurityRoles() {
    }

    public static Role roleOf(Authentication auth) {
        for (GrantedAuthority a : auth.getAuthorities()) {
            String name = a.getAuthority();
            if (name != null && name.startsWith(PREFIX)) {
                try {
                    return Role.valueOf(name.substring(PREFIX.length()));
                } catch (IllegalArgumentException ignored) {
                    // authority ajena al dominio
                }
            }
        }
        throw new IllegalStateException("El usuario autenticado no tiene un perfil válido");
    }

    /** El Actor sale SIEMPRE de la autenticación del servidor, nunca del cliente. */
    public static Actor actorOf(Authentication auth) {
        return new Actor(auth.getName(), roleOf(auth));
    }
}
