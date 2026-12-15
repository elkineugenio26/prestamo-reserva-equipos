package edu.unit5.labloans.config;

import java.time.Clock;

import org.springframework.aop.framework.ProxyFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.NameMatchTransactionAttributeSource;
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import edu.unit5.labloans.application.LoanRequestService;
import edu.unit5.labloans.application.UnitCatalogService;
import edu.unit5.labloans.ports.in.LoanRequestUseCase;
import edu.unit5.labloans.ports.in.UnitCatalogUseCase;
import edu.unit5.labloans.ports.out.ClockPort;
import edu.unit5.labloans.ports.out.LoanRequestRepository;
import edu.unit5.labloans.ports.out.UnitRepository;

/**
 * Wiring del shell: crea los casos de uso (clases sin Spring) y los envuelve en una
 * transacción por llamada. Así "cambio de estado + historial" se guarda todo o nada (NFR-07).
 * Requiere que existan beans de UnitRepository y LoanRequestRepository (adaptadores de ANDY).
 */
@Configuration
public class UseCaseConfig {

    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    ClockPort clockPort(Clock clock) {
        return clock::instant;
    }

    @Bean
    UnitCatalogUseCase unitCatalogUseCase(UnitRepository units, LoanRequestRepository requests,
                                          TransactionManager tm) {
        return transactional(new UnitCatalogService(units, requests), UnitCatalogUseCase.class, tm);
    }

    @Bean
    LoanRequestUseCase loanRequestUseCase(LoanRequestRepository requests, UnitRepository units,
                                          ClockPort clock, TransactionManager tm) {
        return transactional(new LoanRequestService(requests, units, clock), LoanRequestUseCase.class, tm);
    }

    /** Proxy que abre una transacción (REQUIRED, rollback ante RuntimeException) en cada método. */
    static <T> T transactional(T target, Class<T> iface, TransactionManager tm) {
        NameMatchTransactionAttributeSource source = new NameMatchTransactionAttributeSource();
        RuleBasedTransactionAttribute readOnly = new RuleBasedTransactionAttribute();
        readOnly.setReadOnly(true);
        for (String query : new String[] {"get", "list", "search", "availability"}) {
            source.addTransactionalMethod(query, readOnly);
        }
        source.addTransactionalMethod("*", new RuleBasedTransactionAttribute());
        ProxyFactory factory = new ProxyFactory(target);
        factory.setInterfaces(iface);
        factory.addAdvice(new TransactionInterceptor(tm, source));
        return iface.cast(factory.getProxy());
    }
}
