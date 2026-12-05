package br.com.zelo.platform.program;

import jakarta.validation.constraints.NotNull;

record EnrollmentRequest(@NotNull Long beneficiaryId) {
}
