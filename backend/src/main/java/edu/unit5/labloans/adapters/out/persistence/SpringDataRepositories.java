package edu.unit5.labloans.adapters.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** Repositorios Spring Data (detalle interno del adaptador). */
final class SpringDataRepositories {

    private SpringDataRepositories() {
    }

    /**
     * Spring Data no detecta interfaces anidadas por defecto: este ajuste le
     * indica que registre las tres interfaces declaradas aquí abajo.
     */
    @Configuration
    @EnableJpaRepositories(basePackageClasses = SpringDataRepositories.class, considerNestedRepositories = true)
    static class Config {
    }

    interface UserAccountJpa extends JpaRepository<UserAccountEntity, Long> {
        Optional<UserAccountEntity> findByUsername(String username);
    }

    interface UnitJpa extends JpaRepository<UnitEntity, Long> {
    }

    interface LoanRequestJpa extends JpaRepository<LoanRequestEntity, Long>,
            JpaSpecificationExecutor<LoanRequestEntity> {

        List<LoanRequestEntity> findByUnitId(long unitId);

        List<LoanRequestEntity> findByRequester(String requester);
    }
}
