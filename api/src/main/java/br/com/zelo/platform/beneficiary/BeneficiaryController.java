package br.com.zelo.platform.beneficiary;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.zelo.platform.shared.security.CurrentStaff;

@RestController
@RequestMapping("/api/v1/beneficiaries")
public class BeneficiaryController {

	private final BeneficiaryService service;

	public BeneficiaryController(BeneficiaryService service) {
		this.service = service;
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR', 'VOLUNTEER')")
	@GetMapping
	public List<BeneficiaryResponse> search(@RequestParam(required = false) String name,
			@RequestParam(required = false) String documentNumber, @RequestParam(required = false) Long activityId,
			@RequestParam(defaultValue = "ASC") Sort.Direction order,
			@RequestParam(defaultValue = "ACTIVE") BeneficiarySearch.Status status) {
		return service.search(new BeneficiarySearch(name, documentNumber, activityId, order, status));
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR', 'VOLUNTEER')")
	@GetMapping("/{id}")
	public BeneficiaryResponse findById(@PathVariable Long id) {
		return service.findById(id);
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
	@PostMapping
	public ResponseEntity<BeneficiaryResponse> create(@Valid @RequestBody BeneficiaryRequest request) {
		BeneficiaryResponse created = service.create(request);
		return ResponseEntity.created(URI.create("/api/v1/beneficiaries/" + created.id())).body(created);
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
	@PutMapping("/{id}")
	public BeneficiaryResponse update(@PathVariable Long id, @Valid @RequestBody BeneficiaryRequest request) {
		return service.update(id, request);
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
	@PostMapping("/{id}/reactivate")
	public BeneficiaryResponse reactivate(@PathVariable Long id, Authentication authentication) {
		return service.reactivate(id, CurrentStaff.from(authentication).id());
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
		service.deactivate(id, CurrentStaff.from(authentication).id());
		return ResponseEntity.noContent().build();
	}

	@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR')")
	@GetMapping("/{id}/status-history")
	public List<StatusChangeResponse> statusHistory(@PathVariable Long id) {
		return service.statusHistory(id);
	}

}
