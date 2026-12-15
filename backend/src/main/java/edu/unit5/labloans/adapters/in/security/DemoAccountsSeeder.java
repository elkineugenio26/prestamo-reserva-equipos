package edu.unit5.labloans.adapters.in.security;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.UserAccount;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/**
 * Provisión de cuentas sintéticas (no hay registro público). La contraseña llega por la
 * variable de entorno DEMO_PASSWORD, nunca está en el código, y se guarda hasheada.
 * Si la variable no está definida, no se crea ninguna cuenta.
 */
public class DemoAccountsSeeder implements ApplicationRunner {

    public static final Map<String, Role> DEMO_ACCOUNTS = demoAccounts();
    static final int MIN_PASSWORD_LENGTH = 8;

    private static final Logger log = LoggerFactory.getLogger(DemoAccountsSeeder.class);

    private final UserAccountRepository accounts;
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public DemoAccountsSeeder(UserAccountRepository accounts, PasswordEncoder encoder, String demoPassword) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed();
    }

    /** Crea las cuentas que falten. Idempotente: no toca las existentes. */
    public void seed() {
        if (demoPassword == null || demoPassword.length() < MIN_PASSWORD_LENGTH) {
            log.warn("DEMO_PASSWORD no definida o con menos de {} caracteres: no se crean cuentas demo",
                    MIN_PASSWORD_LENGTH);
            return;
        }
        DEMO_ACCOUNTS.forEach((username, role) -> {
            if (accounts.findByUsername(username).isEmpty()) {
                accounts.save(new UserAccount(null, username, encoder.encode(demoPassword), role));
                log.info("Cuenta sintética creada: {} ({})", username, role);
            }
        });
    }

    private static Map<String, Role> demoAccounts() {
        Map<String, Role> m = new LinkedHashMap<>();
        m.put("sol.ana", Role.SOLICITANTE);
        m.put("sol.beto", Role.SOLICITANTE);
        m.put("lab.carla", Role.LABORATORISTA);
        return Map.copyOf(m);
    }
}
