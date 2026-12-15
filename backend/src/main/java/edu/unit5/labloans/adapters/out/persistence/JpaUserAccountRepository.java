package edu.unit5.labloans.adapters.out.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.unit5.labloans.domain.model.UserAccount;
import edu.unit5.labloans.ports.out.UserAccountRepository;

@Component
@Transactional
class JpaUserAccountRepository implements UserAccountRepository {

    private final SpringDataRepositories.UserAccountJpa jpa;

    JpaUserAccountRepository(SpringDataRepositories.UserAccountJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsername(String username) {
        return jpa.findByUsername(username).map(UserAccountEntity::toDomain);
    }

    @Override
    public UserAccount save(UserAccount account) {
        return jpa.saveAndFlush(UserAccountEntity.from(account)).toDomain();
    }
}
