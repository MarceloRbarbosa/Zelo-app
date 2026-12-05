package br.com.zelo.platform.beneficiary;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface BeneficiaryStatusChangeRepository extends JpaRepository<BeneficiaryStatusChange, Long> {

	List<BeneficiaryStatusChange> findAllByBeneficiaryIdOrderByChangedAtDesc(Long beneficiaryId);

}
