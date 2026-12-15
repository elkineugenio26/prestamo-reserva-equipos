package edu.unit5.labloans.adapters.out.persistence;

import edu.unit5.labloans.domain.model.OperationalStatus;
import edu.unit5.labloans.domain.model.Unit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Fila de equipment_unit. Solo el adaptador la conoce; afuera circula {@link Unit}. */
@Entity
@Table(name = "equipment_unit")
class UnitEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String type;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OperationalStatus status;

    @Column(nullable = false)
    private boolean active;

    protected UnitEntity() {
    }

    static UnitEntity from(Unit u) {
        UnitEntity e = new UnitEntity();
        e.id = u.id();
        e.copyFrom(u);
        return e;
    }

    void copyFrom(Unit u) {
        code = u.code();
        name = u.name();
        type = u.type();
        description = u.description();
        status = u.status();
        active = u.active();
    }

    Unit toDomain() {
        return new Unit(id, code, name, type, description, status, active);
    }
}
