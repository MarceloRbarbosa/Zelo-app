package br.com.zelo.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.zelo.platform.shared.exception.ConflictException;
import br.com.zelo.platform.shared.exception.ForbiddenException;
import br.com.zelo.platform.shared.exception.InvalidRequestException;

@ExtendWith(MockitoExtension.class)
class StaffMemberServiceTest {

	@Mock
	private StaffMemberRepository repository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@InjectMocks
	private StaffMemberService service;

	@Test
	void createGivesAProvisionalPasswordAndStoresTheEmailInLowerCase() {
		when(passwordEncoder.encode("password123")).thenReturn("hash");
		when(repository.save(any(StaffMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

		StaffMemberResponse created = service.create(request("Bia@Zelo.org", StaffRole.ROLE_VOLUNTEER),
				StaffRole.ROLE_COORDINATOR);

		assertThat(created.email()).isEqualTo("bia@zelo.org");
		assertThat(created.mustChangePassword()).isTrue();
	}

	@Test
	void createRejectsARoleTheRequesterCannotManage() {
		assertThatThrownBy(() -> service.create(request("bia@zelo.org", StaffRole.ROLE_COORDINATOR),
				StaffRole.ROLE_COORDINATOR))
			.isInstanceOf(ForbiddenException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void createRejectsAnEmailAlreadyRegisteredIgnoringCase() {
		when(repository.existsByEmail("bia@zelo.org")).thenReturn(true);

		assertThatThrownBy(() -> service.create(request("BIA@zelo.org", StaffRole.ROLE_VOLUNTEER), StaffRole.ROLE_ADMIN))
			.isInstanceOf(ConflictException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void blockRejectsTheRequesterOwnAccount() {
		assertThatThrownBy(() -> service.block(1L, 1L, StaffRole.ROLE_ADMIN))
			.isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void blockRejectsAMemberWithTheSameRole() {
		StaffMember coordinator = staff(2L, StaffRole.ROLE_COORDINATOR);
		when(repository.findById(2L)).thenReturn(Optional.of(coordinator));

		assertThatThrownBy(() -> service.block(2L, 1L, StaffRole.ROLE_COORDINATOR))
			.isInstanceOf(ForbiddenException.class);
		assertThat(coordinator.isActive()).isTrue();
	}

	@Test
	void blockAndUnblockAMemberBelowTheRequester() {
		StaffMember volunteer = staff(2L, StaffRole.ROLE_VOLUNTEER);
		when(repository.findById(2L)).thenReturn(Optional.of(volunteer));

		assertThat(service.block(2L, 1L, StaffRole.ROLE_COORDINATOR).status()).isEqualTo(StaffStatus.BLOCKED);
		assertThat(service.unblock(2L, StaffRole.ROLE_COORDINATOR).status()).isEqualTo(StaffStatus.ACTIVE);
	}

	@Test
	void requireExistingListsTheMissingMembers() {
		when(repository.findAllById(List.of(1L, 2L, 3L))).thenReturn(List.of(staff(2L, StaffRole.ROLE_VOLUNTEER)));

		assertThatThrownBy(() -> service.requireExisting(List.of(1L, 2L, 3L)))
			.isInstanceOf(InvalidRequestException.class)
			.hasMessageContaining("[1, 3]");
	}

	private static StaffMemberRequest request(String email, StaffRole role) {
		return new StaffMemberRequest("Bia", email, "password123", StaffMemberType.VOLUNTEER, role);
	}

	private static StaffMember staff(Long id, StaffRole role) {
		StaffMember staff = new StaffMember("Bia", "bia@zelo.org", "hash", StaffMemberType.VOLUNTEER, role);
		ReflectionTestUtils.setField(staff, "id", id);
		return staff;
	}

}
