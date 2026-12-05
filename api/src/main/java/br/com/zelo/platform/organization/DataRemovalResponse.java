package br.com.zelo.platform.organization;

import java.time.Instant;

record DataRemovalResponse(Long id, Long beneficiaryId, Instant removedAt, String removedBy, String note) {
}
