package edu.unit5.labloans.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import edu.unit5.labloans.application.fakes.InMemoryUserAccountRepository;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/** Sustituye solo el almacén de cuentas; filtros, PasswordEncoder, sesión y CSRF son los reales. */
@TestConfiguration
class SecurityTestConfig {

    /** Contraseña sintética SOLO para pruebas. */
    static final String TEST_PASSWORD = "clave-sintetica-de-prueba";

    @Bean
    UserAccountRepository userAccountRepository() {
        return new InMemoryUserAccountRepository();
    }
}
