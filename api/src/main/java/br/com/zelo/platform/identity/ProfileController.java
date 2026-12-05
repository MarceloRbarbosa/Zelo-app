package br.com.zelo.platform.identity;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.zelo.platform.shared.security.CurrentStaff;

// Endpoints for the logged-in member; any authenticated role may use them.
@RestController
@RequestMapping("/api/v1/me")
@PreAuthorize("hasAnyRole('ADMIN', 'COORDINATOR', 'VOLUNTEER')")
public class ProfileController {

	private final ProfileService service;

	public ProfileController(ProfileService service) {
		this.service = service;
	}

	@GetMapping
	public ProfileResponse get(Authentication authentication) {
		return service.get(CurrentStaff.from(authentication).id());
	}

	@PutMapping
	public ProfileResponse update(Authentication authentication, @Valid @RequestBody ProfileUpdateRequest request) {
		return service.update(CurrentStaff.from(authentication).id(), request);
	}

	@PutMapping("/password")
	public ResponseEntity<Void> changePassword(Authentication authentication,
			@Valid @RequestBody PasswordChangeRequest request) {
		service.changePassword(CurrentStaff.from(authentication).id(), request);
		return ResponseEntity.noContent().build();
	}

}
