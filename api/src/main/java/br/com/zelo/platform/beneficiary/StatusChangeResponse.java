package br.com.zelo.platform.beneficiary;

import java.time.Instant;

// changedBy is the member's name, or null if that account no longer exists.
record StatusChangeResponse(BeneficiaryStatus status, Instant changedAt, String changedBy) {
}
