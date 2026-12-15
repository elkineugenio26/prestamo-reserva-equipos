package edu.unit5.labloans.adapters.out.persistence;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;

import edu.unit5.labloans.domain.model.LoanRequest;
import edu.unit5.labloans.domain.model.Period;
import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.StatusChange;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "loan_request")
class LoanRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unit_id", nullable = false)
    private long unitId;

    @Column(nullable = false, length = 50)
    private String requester;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    /** El historial solo crece: el adaptador añade las entradas nuevas, nunca borra. */
    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL)
    @OrderBy("seq ASC")
    @BatchSize(size = 50)
    private List<StatusChangeEntity> history = new ArrayList<>();

    protected LoanRequestEntity() {
    }

    static LoanRequestEntity newFrom(LoanRequest r) {
        LoanRequestEntity e = new LoanRequestEntity();
        e.unitId = r.unitId();
        e.requester = r.requester();
        e.startAt = r.period().start();
        e.endAt = r.period().end();
        e.reason = r.reason();
        e.createdAt = r.createdAt();
        e.updateFrom(r);
        return e;
    }

    /** Copia estado, marcas de tiempo y las entradas de historial que aún no estén guardadas. */
    void updateFrom(LoanRequest r) {
        status = r.status();
        decidedAt = r.decidedAt();
        cancelledAt = r.cancelledAt();
        deliveredAt = r.deliveredAt();
        returnedAt = r.returnedAt();
        List<StatusChange> changes = r.history();
        for (int i = history.size(); i < changes.size(); i++) {
            history.add(new StatusChangeEntity(this, i, changes.get(i)));
        }
    }

    LoanRequest toDomain() {
        return new LoanRequest(id, unitId, requester, new Period(startAt, endAt), reason, status, createdAt,
                decidedAt, cancelledAt, deliveredAt, returnedAt,
                history.stream().map(StatusChangeEntity::toDomain).toList());
    }
}
