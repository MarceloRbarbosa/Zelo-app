package br.com.zelo.platform.beneficiary;

import java.util.List;

enum BeneficiaryStatus {
	ACTIVE,
	INACTIVE,
	// Personal data removed on request (LGPD); only the id remains, linked to history.
	ANONYMIZED;

	// Anonymized beneficiaries are never shown or opened again.
	static final List<BeneficiaryStatus> VISIBLE = List.of(ACTIVE, INACTIVE);

}
