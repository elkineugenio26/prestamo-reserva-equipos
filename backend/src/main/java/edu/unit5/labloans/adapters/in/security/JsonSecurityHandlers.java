package edu.unit5.labloans.adapters.in.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Respuestas JSON de seguridad para la SPA (sin redirecciones ni páginas HTML):
 * 401 anónimo, 403 sin permiso o CSRF inválido, 200/401 en login.
 */
public final class JsonSecurityHandlers {

    private JsonSecurityHandlers() {
    }

    public static void onLoginSuccess(HttpServletRequest req, HttpServletResponse res, Authentication auth)
            throws IOException {
        write(res, HttpStatus.OK, "{\"username\":\"" + escape(auth.getName()) + "\",\"role\":\""
                + SecurityRoles.roleOf(auth) + "\"}");
    }

    public static void onLoginFailure(HttpServletRequest req, HttpServletResponse res, AuthenticationException e)
            throws IOException {
        write(res, HttpStatus.UNAUTHORIZED, error("BAD_CREDENTIALS", "Usuario o contraseña incorrectos"));
    }

    public static void onUnauthenticated(HttpServletRequest req, HttpServletResponse res, AuthenticationException e)
            throws IOException {
        write(res, HttpStatus.UNAUTHORIZED, error("UNAUTHENTICATED", "Debe iniciar sesión"));
    }

    public static void onAccessDenied(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e)
            throws IOException {
        String body = e instanceof CsrfException
                ? error("CSRF_INVALID", "Token CSRF ausente o inválido; obtenga uno nuevo")
                : error("FORBIDDEN", "Su perfil no tiene permiso para esta acción");
        write(res, HttpStatus.FORBIDDEN, body);
    }

    private static String error(String code, String message) {
        return "{\"code\":\"" + code + "\",\"message\":\"" + escape(message) + "\"}";
    }

    private static void write(HttpServletResponse res, HttpStatus status, String json) throws IOException {
        res.setStatus(status.value());
        res.setCharacterEncoding("UTF-8");
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write(json);
    }

    private static String escape(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
