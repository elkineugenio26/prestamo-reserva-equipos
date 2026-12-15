package edu.unit5.labloans.adapters.out.persistence;

import java.time.Instant;

import edu.unit5.labloans.domain.model.RequestStatus;
import edu.unit5.labloans.domain.model.StatusChange;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "loan_request_history")
class StatusChangeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private LoanRequestEntity request;

    @Column(nullable = false)
    private int seq;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private RequestStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private RequestStatus toStatus;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(name = "changed_by", nullable = false, length = 50)
    private String changedBy;

    protected StatusChangeEntity() {
    }

    StatusChangeEntity(LoanRequestEntity request, int seq, StatusChange c) {
        this.request = request;
        this.seq = seq;
        this.fromStatus = c.from();
        this.toStatus = c.to();
        this.changedAt = c.at();
        this.changedBy = c.by();
    }

    StatusChange toDomain() {
        return new StatusChange(fromStatus, toStatus, changedAt, changedBy);
    }
}
