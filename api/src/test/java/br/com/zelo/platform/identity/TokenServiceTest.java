package br.com.zelo.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.zelo.platform.shared.security.SecurityConfig;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-14T12:00:00Z");

	@Mock
	private JwtEncoder encoder;

	@InjectMocks
	private TokenService service;

	@Test
	void issueSignsTheMemberIdAndRoleForEightHours() {
		StaffMember staff = StaffMember.withProvisionalPassword("Ana", "ana@zelo.org", "hash",
				StaffMemberType.COORDINATOR, StaffRole.ROLE_COORDINATOR);
		ReflectionTestUtils.setField(staff, "id", 7L);
		when(encoder.encode(any())).thenReturn(Jwt.withTokenValue("signed").header("alg", "HS256").subject("7").build());

		LoginResponse response = service.issue(staff, NOW);

		ArgumentCaptor<JwtEncoderParameters> parameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
		verify(encoder).encode(parameters.capture());
		JwtClaimsSet claims = parameters.getValue().getClaims();
		assertThat(claims.getSubject()).isEqualTo("7");
		assertThat(claims.getClaimAsString("iss")).isEqualTo(SecurityConfig.ISSUER);
		assertThat(claims.getClaimAsStringList(SecurityConfig.ROLES_CLAIM)).isEqualTo(List.of("ROLE_COORDINATOR"));
		assertThat(claims.getExpiresAt()).isEqualTo(NOW.plus(TokenService.TOKEN_VALIDITY));
		assertThat(response.token()).isEqualTo("signed");
		assertThat(response.expiresAt()).isEqualTo(NOW.plusSeconds(8 * 3600));
		assertThat(response.mustChangePassword()).isTrue();
	}

}
