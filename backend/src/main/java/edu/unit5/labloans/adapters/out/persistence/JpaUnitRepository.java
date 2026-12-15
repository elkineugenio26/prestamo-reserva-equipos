package edu.unit5.labloans.adapters.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.ports.out.UnitRepository;

/** Implementa el puerto UnitRepository con JPA/PostgreSQL. */
@Component
@Transactional
class JpaUnitRepository implements UnitRepository {

    private final SpringDataRepositories.UnitJpa jpa;

    JpaUnitRepository(SpringDataRepositories.UnitJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Unit save(Unit unit) {
        UnitEntity entity = unit.id() == null
                ? UnitEntity.from(unit)
                : jpa.findById(unit.id()).orElseGet(() -> UnitEntity.from(unit));
        entity.copyFrom(unit);
        // saveAndFlush: los errores de restricción (p. ej. código duplicado) aparecen aquí y no al commit
        return jpa.saveAndFlush(entity).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Unit> findById(long id) {
        return jpa.findById(id).map(UnitEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Unit> findAll() {
        return jpa.findAll(Sort.by("code")).stream().map(UnitEntity::toDomain).toList();
    }
}
