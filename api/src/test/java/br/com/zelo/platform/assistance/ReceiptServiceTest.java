package br.com.zelo.platform.assistance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.zelo.platform.identity.StaffMemberService;
import br.com.zelo.platform.identity.StaffSummary;
import br.com.zelo.platform.shared.exception.InvalidRequestException;
import br.com.zelo.platform.shared.security.CurrentStaff;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceTest {

	private static final CurrentStaff COORDINATOR = new CurrentStaff("3", false);

	private static final LocalDate DATE = LocalDate.of(2026, 11, 14);

	@Mock
	private ReceiptRepository repository;

	@Mock
	private AssistanceItemService itemService;

	@Mock
	private StaffMemberService staffMemberService;

	@InjectMocks
	private ReceiptService service;

	@Test
	void createRecordsWhoReceivedFromTheLoggedInMember() {
		AssistanceItem item = new AssistanceItem("Cesta básica", null);
		ReflectionTestUtils.setField(item, "id", 1L);
		when(itemService.findActive(1L)).thenReturn(item);
		when(repository.save(any(Receipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(staffMemberService.findSummaries(List.of(3L))).thenReturn(List.of(new StaffSummary(3L, "Carla")));

		ReceiptResponse response = service.create(new ReceiptRequest(1L, 5, DATE, "Mercado", null), COORDINATOR);

		assertThat(response.itemName()).isEqualTo("Cesta básica");
		assertThat(response.quantity()).isEqualTo(5);
		assertThat(response.recordedBy()).isEqualTo("Carla");
	}

	@Test
	void listAcceptsAPeriodOfUpToAYear() {
		LocalDate from = LocalDate.of(2026, 1, 1);
		LocalDate to = from.plusDays(ReceiptService.MAX_PERIOD_DAYS - 1);
		when(repository.findAllByReceivedAtBetweenOrderByReceivedAtDescIdDesc(from, to)).thenReturn(List.of());

		assertThat(service.list(from, to)).isEmpty();
	}

	@Test
	void listRejectsAPeriodLongerThanAYear() {
		LocalDate from = LocalDate.of(2026, 1, 1);

		assertThatThrownBy(() -> service.list(from, from.plusDays(ReceiptService.MAX_PERIOD_DAYS)))
			.isInstanceOf(InvalidRequestException.class);
		verifyNoInteractions(repository);
	}

	@Test
	void listRejectsAPeriodThatEndsBeforeItStarts() {
		assertThatThrownBy(() -> service.list(DATE, DATE.minusDays(1))).isInstanceOf(InvalidRequestException.class);
		verifyNoInteractions(repository);
	}

}
