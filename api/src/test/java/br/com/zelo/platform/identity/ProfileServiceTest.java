package br.com.zelo.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.zelo.platform.shared.exception.InvalidRequestException;
import br.com.zelo.platform.shared.exception.NotFoundException;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

	@Mock
	private StaffMemberRepository repository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@InjectMocks
	private ProfileService service;

	private StaffMember staff;

	@BeforeEach
	void setUp() {
		staff = StaffMember.withProvisionalPassword("Ana", "ana@zelo.org", "old-hash", StaffMemberType.COORDINATOR,
				StaffRole.ROLE_COORDINATOR);
	}

	@Test
	void changePasswordStoresTheNewHashAndEndsTheProvisionalPassword() {
		when(repository.findById(1L)).thenReturn(Optional.of(staff));
		when(passwordEncoder.matches("provisional", "old-hash")).thenReturn(true);
		when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

		service.changePassword(1L, new PasswordChangeRequest("provisional", "new-password"));

		assertThat(staff.getPasswordHash()).isEqualTo("new-hash");
		assertThat(staff.isMustChangePassword()).isFalse();
	}

	@Test
	void changePasswordRejectsAWrongCurrentPassword() {
		when(repository.findById(1L)).thenReturn(Optional.of(staff));
		when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

		assertThatThrownBy(() -> service.changePassword(1L, new PasswordChangeRequest("wrong", "new-password")))
			.isInstanceOf(InvalidRequestException.class);
		assertThat(staff.getPasswordHash()).isEqualTo("old-hash");
	}

	@Test
	void changePasswordRejectsTheSamePassword() {
		when(repository.findById(1L)).thenReturn(Optional.of(staff));
		when(passwordEncoder.matches("same-password", "old-hash")).thenReturn(true);

		assertThatThrownBy(() -> service.changePassword(1L, new PasswordChangeRequest("same-password", "same-password")))
			.isInstanceOf(InvalidRequestException.class);
		assertThat(staff.isMustChangePassword()).isTrue();
	}

	@Test
	void updateRenamesTheMember() {
		when(repository.findById(1L)).thenReturn(Optional.of(staff));

		assertThat(service.update(1L, new ProfileUpdateRequest("Ana Lima")).fullName()).isEqualTo("Ana Lima");
	}

	@Test
	void getRejectsAnUnknownMember() {
		when(repository.findById(9L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.get(9L)).isInstanceOf(NotFoundException.class);
	}

}
