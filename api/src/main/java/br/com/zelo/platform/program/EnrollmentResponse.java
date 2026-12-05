package br.com.zelo.platform.program;

import java.time.LocalDate;

record EnrollmentResponse(
		Long beneficiaryId,
		String fullName,
		EnrollmentStatus status,
		LocalDate leftAt) {
}
