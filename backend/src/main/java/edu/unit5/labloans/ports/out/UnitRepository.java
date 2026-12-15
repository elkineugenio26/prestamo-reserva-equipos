package edu.unit5.labloans.ports.out;

import java.util.List;
import java.util.Optional;

import edu.unit5.labloans.domain.model.Unit;

/** Implementado por ANDY con JPA/PostgreSQL. No hay delete: las unidades se desactivan. */
public interface UnitRepository {

    /** Inserta si {@code id} es null; si no, actualiza. Devuelve la unidad con su id. */
    Unit save(Unit unit);

    Optional<Unit> findById(long id);

    List<Unit> findAll();
}
