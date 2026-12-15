package edu.unit5.labloans.adapters.in.security;

import java.util.Map;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.unit5.labloans.domain.model.Actor;

/**
 * Login y logout los atienden los filtros de Spring Security (ver SecurityConfig).
 * Aquí solo: obtener el token CSRF vigente y consultar la sesión actual.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** Token CSRF vigente para esta sesión. React lo pide antes de cada mutación y tras login/logout. */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @GetMapping("/me")
    public Map<String, String> me(Actor actor) {
        return Map.of("username", actor.username(), "role", actor.role().name());
    }
}
