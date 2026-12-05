package br.com.zelo.platform.event;

import java.time.Instant;

record ParticipantResponse(
		Long beneficiaryId,
		String fullName,
		Instant registeredAt,
		boolean attended) {
}
