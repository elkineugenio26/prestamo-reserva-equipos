package edu.unit5.labloans.ports.out;

import java.util.Optional;

import edu.unit5.labloans.domain.model.UserAccount;

/** Cuentas sintéticas. Lo usa el adaptador de seguridad para cargar usuarios y sembrar las demo. */
public interface UserAccountRepository {

    Optional<UserAccount> findByUsername(String username);

    UserAccount save(UserAccount account);
}
