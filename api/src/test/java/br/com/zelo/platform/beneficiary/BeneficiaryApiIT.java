package br.com.zelo.platform.beneficiary;

import static br.com.zelo.platform.SecurityTestSupport.admin;
import static br.com.zelo.platform.SecurityTestSupport.coordinator;
import static br.com.zelo.platform.SecurityTestSupport.volunteer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import br.com.zelo.platform.ActiveAccountsTestConfiguration;
import br.com.zelo.platform.TestcontainersConfiguration;

@Import({ TestcontainersConfiguration.class, ActiveAccountsTestConfiguration.class })
@SpringBootTest
@AutoConfigureMockMvc
class BeneficiaryApiIT {

	private static final String URL = "/api/v1/beneficiaries";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void cleanDatabase() {
		jdbcTemplate.execute("TRUNCATE attendances, activities, beneficiaries, staff_members RESTART IDENTITY CASCADE");
		// Deactivating and reactivating record who did it, so the token needs a real member.
		jdbcTemplate.update("""
				INSERT INTO staff_members (full_name, email, password_hash, member_type, role)
				VALUES ('Clara Coordenadora', 'clara@zelo.local', 'x', 'COORDINATOR', 'ROLE_COORDINATOR')
				""");
	}

	@Test
	void createPersistsBeneficiary() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", URL + "/1"))
			.andExpect(jsonPath("$.status").value("ACTIVE"));

		assertThat(jdbcTemplate.queryForObject("SELECT full_name FROM beneficiaries WHERE id = 1", String.class))
			.isEqualTo("Ana Souza");
	}

	@Test
	void createWithDuplicateCpfReturnsConflictWithTheExistingRecord() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isCreated());
		mockMvc.perform(delete(URL + "/1").with(coordinator(1))).andExpect(status().isNoContent());

		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.beneficiaryId").value(1))
			.andExpect(jsonPath("$.fullName").value("Ana Souza"))
			.andExpect(jsonPath("$.status").value("INACTIVE"));

		mockMvc.perform(post(URL + "/1/reactivate").with(coordinator(1)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void statusHistoryListsDeactivationsAndReactivationsWithWhoMadeThem() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isCreated());
		mockMvc.perform(delete(URL + "/1").with(coordinator(1))).andExpect(status().isNoContent());
		mockMvc.perform(post(URL + "/1/reactivate").with(coordinator(1))).andExpect(status().isOk());
		// Reactivating someone already active changes nothing and leaves no entry.
		mockMvc.perform(post(URL + "/1/reactivate").with(coordinator(1))).andExpect(status().isOk());

		mockMvc.perform(get(URL + "/1/status-history").with(admin()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].status").value("ACTIVE"))
			.andExpect(jsonPath("$[0].changedBy").value("Clara Coordenadora"))
			.andExpect(jsonPath("$[1].status").value("INACTIVE"))
			.andExpect(jsonPath("$[1].changedAt").exists());
	}

	@Test
	void statusHistoryIsForAdminsAndCoordinatorsOnly() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isCreated());

		mockMvc.perform(get(URL + "/1/status-history").with(volunteer())).andExpect(status().isForbidden());
	}

	@Test
	void cpfIsRequiredAndMustBeValid() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body(null)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.documentNumber").exists());
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224724")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.documentNumber").value("must be a valid CPF"));
	}

	@Test
	void deleteKeepsRowAsInactiveAndListsItOnlyWhenAsked() throws Exception {
		mockMvc.perform(post(URL).with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("52998224725")))
			.andExpect(status().isCreated());

		mockMvc.perform(delete(URL + "/1").with(coordinator(1))).andExpect(status().isNoContent());

		assertThat(jdbcTemplate.queryForObject("SELECT status FROM beneficiaries WHERE id = 1", String.class))
			.isEqualTo("INACTIVE");
		mockMvc.perform(get(URL + "/1").with(admin())).andExpect(jsonPath("$.status").value("INACTIVE"));
		mockMvc.perform(get(URL).with(admin())).andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get(URL).with(admin()).param("status", "ALL")).andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get(URL).with(admin()).param("status", "INACTIVE"))
			.andExpect(jsonPath("$[0].status").value("INACTIVE"));
	}

	@Test
	void searchFiltersByNameDocumentAndActivityAndSortsByName() throws Exception {
		jdbcTemplate.update("""
				INSERT INTO beneficiaries (full_name, document_number, birth_date, phone_number, status) VALUES
				('Ana Souza', '11111111111', '2012-01-01', '22900000001', 'ACTIVE'),
				('Bruno Souza', '22222222222', '2012-01-01', '22900000002', 'ACTIVE'),
				('Carla Dias', '33333333333', '2012-01-01', '22900000003', 'ACTIVE'),
				('Davi Souza', '44444444444', '2012-01-01', '22900000004', 'INACTIVE')
				""");
		jdbcTemplate.update("INSERT INTO activities (title, start_date) VALUES ('Capoeira', '2026-11-02')");
		jdbcTemplate.update("""
				INSERT INTO enrollments (activity_id, beneficiary_id, status, left_at) VALUES
				(1, 1, 'ACTIVE', NULL), (1, 3, 'ACTIVE', NULL), (1, 2, 'LEFT', '2026-11-05')
				""");

		mockMvc.perform(get(URL).with(volunteer()).param("name", "souza").param("order", "DESC"))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].fullName").value("Bruno Souza"))
			.andExpect(jsonPath("$[1].fullName").value("Ana Souza"));
		mockMvc.perform(get(URL).with(admin()).param("documentNumber", "11111111111"))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].fullName").value("Ana Souza"));
		mockMvc.perform(get(URL).with(admin()).param("activityId", "1"))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].fullName").value("Ana Souza"))
			.andExpect(jsonPath("$[1].fullName").value("Carla Dias"));
	}

	@Test
	void searchIgnoresAccentsOnBothSides() throws Exception {
		jdbcTemplate.update("""
				INSERT INTO beneficiaries (full_name, document_number, birth_date, phone_number, status) VALUES
				('João Pedro Alves', '22900000001', '2012-01-01', '22900000001', 'ACTIVE'),
				('Jose Maria', '22900000002', '2012-01-01', '22900000002', 'ACTIVE')
				""");

		mockMvc.perform(get(URL).with(admin()).param("name", "joao")).andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get(URL).with(admin()).param("name", "JOSÉ")).andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void searchMatchesTheStartOfAnyWordOfTheName() throws Exception {
		jdbcTemplate.update("""
				INSERT INTO beneficiaries (full_name, document_number, birth_date, phone_number, status) VALUES
				('Murilo Souza', '22900000001', '2012-01-01', '22900000001', 'ACTIVE'),
				('Ana Muniz', '22900000002', '2012-01-01', '22900000002', 'ACTIVE'),
				('Carlos Muamba', '22900000003', '2012-01-01', '22900000003', 'ACTIVE'),
				('Samuel Dias', '22900000004', '2012-01-01', '22900000004', 'ACTIVE')
				""");

		mockMvc.perform(get(URL).with(admin()).param("name", "mU"))
			.andExpect(jsonPath("$.length()").value(3))
			.andExpect(jsonPath("$[0].fullName").value("Ana Muniz"))
			.andExpect(jsonPath("$[1].fullName").value("Carlos Muamba"))
			.andExpect(jsonPath("$[2].fullName").value("Murilo Souza"));
		mockMvc.perform(get(URL).with(admin()).param("name", "m")).andExpect(jsonPath("$.length()").value(3));
		mockMvc.perform(get(URL).with(admin()).param("name", "ana mu")).andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void searchTreatsPercentAndUnderscoreLiterally() throws Exception {
		jdbcTemplate.update("""
				INSERT INTO beneficiaries (full_name, document_number, birth_date, phone_number, status)
				VALUES ('Ana Souza', '22900000001', '2012-01-01', '22900000001', 'ACTIVE')
				""");

		mockMvc.perform(get(URL).with(admin()).param("name", "%")).andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get(URL).with(admin()).param("name", "_")).andExpect(jsonPath("$.length()").value(0));
	}

	private static String body(String documentNumber) {
		String document = documentNumber == null ? "null" : "\"" + documentNumber + "\"";
		return """
				{"fullName": "Ana Souza", "documentNumber": %s, "birthDate": "2012-03-10", "phoneNumber": "22999990000"}
				""".formatted(document);
	}

}
