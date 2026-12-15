package edu.unit5.labloans.config;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

import edu.unit5.labloans.adapters.in.security.AccountUserDetailsService;
import edu.unit5.labloans.adapters.in.security.DemoAccountsSeeder;
import edu.unit5.labloans.adapters.in.security.JsonSecurityHandlers;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/**
 * Seguridad (FR-11, FR-12, NFR-14). Responsable: ELKIN.
 * <ul>
 *   <li>Sesión server-side (cookie JSESSIONID HttpOnly); sin tokens en el navegador.</li>
 *   <li>CSRF activo para toda mutación, incluido login y logout. El token se obtiene con
 *       GET /api/auth/csrf y cambia tras login/logout.</li>
 *   <li>Anónimo → 401; autenticado sin permiso o CSRF inválido → 403 (JSON).</li>
 *   <li>Login: POST /api/auth/login (form-urlencoded: username, password). Logout: POST /api/auth/logout → 204.</li>
 * </ul>
 */
@Configuration
public class SecurityConfig {

    private static final String LAB = "LABORATORISTA";
    private static final String SOL = "SOLICITANTE";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                .requestMatchers(GET, "/api/health", "/api/auth/csrf").permitAll()
                .requestMatchers(POST, "/api/auth/login").permitAll()
                .requestMatchers("/api/auth/**").authenticated()
                // Catálogo: ambos consultan; solo LABORATORISTA administra
                .requestMatchers(GET, "/api/units", "/api/units/**").authenticated()
                .requestMatchers("/api/units", "/api/units/**").hasRole(LAB)
                // Solicitudes
                .requestMatchers(POST, "/api/requests").hasRole(SOL)
                .requestMatchers(POST, "/api/requests/*/cancel").hasRole(SOL)
                .requestMatchers(POST, "/api/requests/*/approve", "/api/requests/*/reject",
                        "/api/requests/*/deliver", "/api/requests/*/return").hasRole(LAB)
                .requestMatchers(GET, "/api/requests", "/api/requests/**").authenticated()
                // Todo lo demás se niega por defecto
                .anyRequest().denyAll())
            .formLogin(form -> form
                .loginPage("/api/auth/login")            // evita la página HTML de login por defecto
                .loginProcessingUrl("/api/auth/login")
                .successHandler(JsonSecurityHandlers::onLoginSuccess)
                .failureHandler(JsonSecurityHandlers::onLoginFailure))
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
            .csrf(Customizer.withDefaults())             // NO desactivar (NFR-14)
            .httpBasic(basic -> basic.disable())
            .requestCache(cache -> cache.disable())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(JsonSecurityHandlers::onUnauthenticated)
                .accessDeniedHandler(JsonSecurityHandlers::onAccessDenied));
        return http.build();
    }

    /** PasswordEncoder adaptativo: bcrypt por defecto, con prefijo {id} para poder migrar. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserAccountRepository accounts) {
        return new AccountUserDetailsService(accounts);
    }

    @Bean
    DemoAccountsSeeder demoAccountsSeeder(UserAccountRepository accounts, PasswordEncoder encoder,
                                          @Value("${app.demo.password:}") String demoPassword) {
        return new DemoAccountsSeeder(accounts, encoder, demoPassword);
    }
}
