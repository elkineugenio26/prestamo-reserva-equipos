package edu.unit5.labloans.application.fakes;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import edu.unit5.labloans.domain.model.UserAccount;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/** Fake en memoria de cuentas. NO prueba persistencia PostgreSQL (eso lo cubre el adaptador JPA). */
public class InMemoryUserAccountRepository implements UserAccountRepository {

    private final Map<String, UserAccount> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public Optional<UserAccount> findByUsername(String username) {
        return Optional.ofNullable(data.get(username));
    }

    @Override
    public UserAccount save(UserAccount a) {
        UserAccount stored = a.id() == null
                ? new UserAccount(sequence.incrementAndGet(), a.username(), a.passwordHash(), a.role())
                : a;
        data.put(stored.username(), stored);
        return stored;
    }
}
