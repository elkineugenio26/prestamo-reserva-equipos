package edu.unit5.labloans.adapters.web;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import edu.unit5.labloans.application.LoanRequestService;
import edu.unit5.labloans.application.UnitCatalogService;
import edu.unit5.labloans.application.fakes.InMemoryLoanRequestRepository;
import edu.unit5.labloans.application.fakes.InMemoryUnitRepository;
import edu.unit5.labloans.application.fakes.InMemoryUserAccountRepository;
import edu.unit5.labloans.application.fakes.MutableClock;
import edu.unit5.labloans.domain.Fixtures;
import edu.unit5.labloans.ports.in.LoanRequestUseCase;
import edu.unit5.labloans.ports.in.UnitCatalogUseCase;
import edu.unit5.labloans.ports.out.UserAccountRepository;

/**
 * Sustituye los puertos por implementaciones de prueba en memoria (sin base de datos).
 * Demuestra contratos HTTP y autorización; NO demuestra persistencia PostgreSQL.
 */
@TestConfiguration
class WebTestConfig {

    @Bean
    MutableClock clock() {
        return new MutableClock(Fixtures.T0);
    }

    @Bean
    InMemoryUnitRepository unitRepository() {
        return new InMemoryUnitRepository();
    }

    @Bean
    InMemoryLoanRequestRepository loanRequestRepository() {
        return new InMemoryLoanRequestRepository();
    }

    @Bean
    UserAccountRepository userAccountRepository() {
        return new InMemoryUserAccountRepository();
    }

    @Bean
    UnitCatalogUseCase unitCatalogUseCase(InMemoryUnitRepository units, InMemoryLoanRequestRepository requests) {
        return new UnitCatalogService(units, requests);
    }

    @Bean
    LoanRequestUseCase loanRequestUseCase(InMemoryLoanRequestRepository requests, InMemoryUnitRepository units,
                                          MutableClock clock) {
        return new LoanRequestService(requests, units, clock);
    }
}
