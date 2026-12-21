package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerProfileService {

	private final CustomerProfileRepository customerProfileRepository;

	public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
		this.customerProfileRepository = customerProfileRepository;
	}

	@Transactional
	public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
		String email = ServiceInputHelper.requireNonBlank(request.getEmail(), "Email");
		ensureEmailAvailable(email, null);

		CustomerProfile profile = new CustomerProfile(
				ServiceInputHelper.requireNonBlank(request.getName(), "Name"),
				email,
				ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"),
				ServiceInputHelper.normalizeTags(request.getTags())
		);

		CustomerProfile saved = customerProfileRepository.save(profile);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<CustomerProfileResponse> findAll() {
		return customerProfileRepository.findAll()
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public CustomerProfileResponse findById(Long id) {
		CustomerProfile profile = getProfileOrThrow(id);
		return toResponse(profile);
	}

	@Transactional
	public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
		CustomerProfile existing = getProfileOrThrow(id);
		String email = ServiceInputHelper.requireNonBlank(request.getEmail(), "Email");
		ensureEmailAvailable(email, id);

		existing.setName(ServiceInputHelper.requireNonBlank(request.getName(), "Name"));
		existing.setEmail(email);
		existing.setDescription(ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"));
		existing.setTags(ServiceInputHelper.normalizeTags(request.getTags()));

		CustomerProfile saved = customerProfileRepository.save(existing);
		return toResponse(saved);
	}

	@Transactional
	public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
		CustomerProfile existing = getProfileOrThrow(id);

		if (request.getName() != null) {
			existing.setName(ServiceInputHelper.requireNonBlank(request.getName(), "Name"));
		}
		if (request.getEmail() != null) {
			String email = ServiceInputHelper.requireNonBlank(request.getEmail(), "Email");
			ensureEmailAvailable(email, id);
			existing.setEmail(email);
		}
		if (request.getDescription() != null) {
			existing.setDescription(ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"));
		}
		if (request.getTags() != null) {
			existing.setTags(ServiceInputHelper.normalizeTags(request.getTags()));
		}

		CustomerProfile saved = customerProfileRepository.save(existing);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<CustomerProfileResponse> searchByTag(String tag) {
		String trimmedTag = ServiceInputHelper.requireNonBlank(tag, "Tag");
		return customerProfileRepository.findDistinctByTag(trimmedTag)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	private CustomerProfile getProfileOrThrow(Long id) {
		return customerProfileRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Customer profile not found with id: " + id
				));
	}

	private void ensureEmailAvailable(String email, Long currentProfileId) {
		Optional<CustomerProfile> existingWithEmail = customerProfileRepository.findByEmailIgnoreCase(email);
		if (existingWithEmail.isPresent() && !existingWithEmail.get().getId().equals(currentProfileId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"A customer profile with email '" + email + "' already exists"
			);
		}
	}

	private CustomerProfileResponse toResponse(CustomerProfile profile) {
		return new CustomerProfileResponse(
				profile.getId(),
				profile.getName(),
				profile.getEmail(),
				profile.getDescription(),
				new ArrayList<>(profile.getTags())
		);
	}
}
