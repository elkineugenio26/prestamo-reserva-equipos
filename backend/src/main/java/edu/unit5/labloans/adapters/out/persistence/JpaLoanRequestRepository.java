package edu.unit5.labloans.adapters.out.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.unit5.labloans.domain.exception.NotFoundException;
import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.RequestFilter;
import edu.unit5.labloans.ports.out.LoanRequestRepository;
import jakarta.persistence.criteria.Predicate;

/**
 * Implementa el puerto LoanRequestRepository. Guarda la solicitud y sus entradas nuevas de
 * historial en la misma transacción (la abre el caso de uso; aquí solo se une a ella).
 */
@Component
@Transactional
class JpaLoanRequestRepository implements LoanRequestRepository {

    private static final Sort ORDER = Sort.by(Sort.Order.desc("startAt"), Sort.Order.desc("id"));

    private final SpringDataRepositories.LoanRequestJpa jpa;

    JpaLoanRequestRepository(SpringDataRepositories.LoanRequestJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public LoanRequest save(LoanRequest request) {
        LoanRequestEntity entity;
        if (request.id() == null) {
            entity = LoanRequestEntity.newFrom(request);
        } else {
            entity = jpa.findById(request.id())
                    .orElseThrow(() -> new NotFoundException("La solicitud " + request.id() + " no existe"));
            entity.updateFrom(request);
        }
        // saveAndFlush: si la restricción anti-traslape salta, se ve aquí dentro del caso de uso
        return jpa.saveAndFlush(entity).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LoanRequest> findById(long id) {
        return jpa.findById(id).map(LoanRequestEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanRequest> findByUnitId(long unitId) {
        return jpa.findByUnitId(unitId).stream().map(LoanRequestEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanRequest> findByRequester(String requester) {
        return jpa.findByRequester(requester).stream().map(LoanRequestEntity::toDomain).toList();
    }

    /** Equivalente en SQL a {@link RequestFilter#matches}: rango [from, to) por traslape de periodo. */
    @Override
    @Transactional(readOnly = true)
    public List<LoanRequest> search(RequestFilter f) {
        Specification<LoanRequestEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.status() != null) {
                p.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.unitId() != null) {
                p.add(cb.equal(root.get("unitId"), f.unitId()));
            }
            if (f.requester() != null) {
                p.add(cb.equal(root.get("requester"), f.requester()));
            }
            if (f.from() != null) {
                p.add(cb.greaterThan(root.get("endAt"), f.from()));
            }
            if (f.to() != null) {
                p.add(cb.lessThan(root.get("startAt"), f.to()));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        return jpa.findAll(spec, ORDER).stream().map(LoanRequestEntity::toDomain).toList();
    }
}
