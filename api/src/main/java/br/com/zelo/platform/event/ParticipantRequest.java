package br.com.zelo.platform.event;

import jakarta.validation.constraints.NotNull;

record ParticipantRequest(@NotNull Long beneficiaryId) {
}
