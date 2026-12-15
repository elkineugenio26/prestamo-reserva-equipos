package edu.unit5.labloans.application.fakes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import edu.unit5.labloans.domain.model.Unit;
import edu.unit5.labloans.ports.out.UnitRepository;

/** Fake en memoria: los datos viven solo durante el test. NO prueba persistencia PostgreSQL. */
public class InMemoryUnitRepository implements UnitRepository {

    private final Map<Long, Unit> data = new TreeMap<>();
    private long sequence = 0;

    @Override
    public Unit save(Unit unit) {
        Unit stored = unit.id() == null ? unit.withId(++sequence) : unit;
        data.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Optional<Unit> findById(long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<Unit> findAll() {
        return new ArrayList<>(data.values());
    }
}
