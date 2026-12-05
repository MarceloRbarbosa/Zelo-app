package br.com.zelo.platform.identity;

import java.time.Instant;

record LoginResponse(String token, Instant expiresAt, boolean mustChangePassword) {
}
