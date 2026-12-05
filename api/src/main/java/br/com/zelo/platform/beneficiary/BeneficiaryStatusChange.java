package br.com.zelo.platform.beneficiary;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

// One deactivation or reactivation of a beneficiary, with who did it.
@Entity
@Table(name = "beneficiary_status_changes")
class BeneficiaryStatusChange {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "beneficiary_id", nullable = false)
	private Long beneficiaryId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 10)
	private BeneficiaryStatus status;

	@Column(name = "changed_at", nullable = false, updatable = false)
	private Instant changedAt;

	@Column(name = "changed_by", nullable = false)
	private Long changedBy;

	protected BeneficiaryStatusChange() {
	}

	public BeneficiaryStatusChange(Long beneficiaryId, BeneficiaryStatus status, Long changedBy) {
		this.beneficiaryId = beneficiaryId;
		this.status = status;
		this.changedBy = changedBy;
	}

	@PrePersist
	void onCreate() {
		this.changedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Long getBeneficiaryId() {
		return beneficiaryId;
	}

	public BeneficiaryStatus getStatus() {
		return status;
	}

	public Instant getChangedAt() {
		return changedAt;
	}

	public Long getChangedBy() {
		return changedBy;
	}

}
