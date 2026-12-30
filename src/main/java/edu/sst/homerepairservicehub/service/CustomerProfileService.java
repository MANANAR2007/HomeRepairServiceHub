package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class CustomerProfileService {

	private final CustomerProfileRepository customerProfileRepository;

	public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
		this.customerProfileRepository = customerProfileRepository;
	}

	@Transactional
	public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
		String name = ServiceInputHelper.requireTrimmedLength(
				request.getName(),
				"Name",
				ServiceInputHelper.MIN_TEXT_LENGTH,
				ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
		);
		String email = ServiceInputHelper.requireTrimmedEmail(request.getEmail());
		String description = ServiceInputHelper.requireTrimmedLength(
				request.getDescription(),
				"Description",
				ServiceInputHelper.MIN_DESCRIPTION_LENGTH,
				ServiceInputHelper.MAX_DESCRIPTION_LENGTH
		);
		Set<String> tags = ServiceInputHelper.normalizeTags(request.getTags());
		ensureEmailAvailable(email, null);

		CustomerProfile profile = new CustomerProfile(name, email, description, tags);
		CustomerProfile saved = saveProfile(profile, email);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public CustomerProfilePageResponse findAll(int page, int size) {
		Pageable pageable = ServiceInputHelper.buildPageable(page, size);
		Page<CustomerProfile> result = customerProfileRepository.findAll(pageable);
		return toPageResponse(result);
	}

	@Transactional(readOnly = true)
	public CustomerProfileResponse findById(Long id) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		CustomerProfile profile = getProfileOrThrow(id);
		return toResponse(profile);
	}

	@Transactional
	public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		CustomerProfile existing = getProfileOrThrow(id);

		String name = ServiceInputHelper.requireTrimmedLength(
				request.getName(),
				"Name",
				ServiceInputHelper.MIN_TEXT_LENGTH,
				ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
		);
		String email = ServiceInputHelper.requireTrimmedEmail(request.getEmail());
		String description = ServiceInputHelper.requireTrimmedLength(
				request.getDescription(),
				"Description",
				ServiceInputHelper.MIN_DESCRIPTION_LENGTH,
				ServiceInputHelper.MAX_DESCRIPTION_LENGTH
		);
		Set<String> tags = ServiceInputHelper.normalizeTags(request.getTags());
		ensureEmailAvailable(email, id);

		existing.setName(name);
		existing.setEmail(email);
		existing.setDescription(description);
		existing.setTags(tags);

		CustomerProfile saved = saveProfile(existing, email);
		return toResponse(saved);
	}

	@Transactional
	public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		CustomerProfile existing = getProfileOrThrow(id);

		String nextName = null;
		if (request.hasName()) {
			nextName = ServiceInputHelper.requireTrimmedLength(
					request.getName(),
					"Name",
					ServiceInputHelper.MIN_TEXT_LENGTH,
					ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
			);
		}

		String nextEmail = null;
		if (request.hasEmail()) {
			nextEmail = ServiceInputHelper.requireTrimmedEmail(request.getEmail());
			ensureEmailAvailable(nextEmail, id);
		}

		String nextDescription = null;
		if (request.hasDescription()) {
			nextDescription = ServiceInputHelper.requireTrimmedLength(
					request.getDescription(),
					"Description",
					ServiceInputHelper.MIN_DESCRIPTION_LENGTH,
					ServiceInputHelper.MAX_DESCRIPTION_LENGTH
			);
		}

		Set<String> nextTags = null;
		if (request.hasTags()) {
			nextTags = ServiceInputHelper.normalizeTags(request.getTags());
		}

		if (nextName != null) {
			existing.setName(nextName);
		}
		if (nextEmail != null) {
			existing.setEmail(nextEmail);
		}
		if (nextDescription != null) {
			existing.setDescription(nextDescription);
		}
		if (nextTags != null) {
			existing.setTags(nextTags);
		}

		String emailForConflict = nextEmail != null ? nextEmail : existing.getEmail();
		CustomerProfile saved = saveProfile(existing, emailForConflict);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public CustomerProfilePageResponse searchByTag(String tag, int page, int size) {
		String trimmedTag = ServiceInputHelper.requireTrimmedLength(
				tag,
				"Tag",
				ServiceInputHelper.MIN_TAG_LENGTH,
				ServiceInputHelper.MAX_TAG_LENGTH
		);
		Pageable pageable = ServiceInputHelper.buildPageable(page, size);
		Page<CustomerProfile> result = customerProfileRepository.findDistinctByTag(trimmedTag, pageable);
		return toPageResponse(result);
	}

	private CustomerProfile getProfileOrThrow(Long id) {
		return customerProfileRepository.findById(id)
				.orElseThrow(() -> new CustomerProfileNotFoundException(id));
	}

	private void ensureEmailAvailable(String email, Long currentProfileId) {
		Optional<CustomerProfile> existingWithEmail = customerProfileRepository.findByEmailIgnoreCase(email);
		if (existingWithEmail.isPresent() && !existingWithEmail.get().getId().equals(currentProfileId)) {
			throw new DuplicateCustomerProfileEmailException(email);
		}
	}

	private CustomerProfile saveProfile(CustomerProfile profile, String email) {
		try {
			return customerProfileRepository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException ex) {
			if (isEmailUniqueViolation(ex)) {
				throw new DuplicateCustomerProfileEmailException(email, ex);
			}
			throw ex;
		}
	}

	private boolean isEmailUniqueViolation(Throwable throwable) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof SQLException sqlEx && "23505".equals(sqlEx.getSQLState())) {
				String message = sqlEx.getMessage() != null ? sqlEx.getMessage().toLowerCase(Locale.ROOT) : "";
				if (message.contains("email") || message.contains("uk_customer_profiles_email_lower")
						|| message.contains("customer_profiles")) {
					return true;
				}
			}
			current = current.getCause();
		}
		return false;
	}

	private CustomerProfilePageResponse toPageResponse(Page<CustomerProfile> pageResult) {
		List<CustomerProfileResponse> content = pageResult.getContent()
				.stream()
				.map(this::toResponse)
				.toList();
		long totalElements = pageResult.getTotalElements();
		int totalPages = totalElements == 0 ? 0 : pageResult.getTotalPages();
		boolean first = totalElements == 0 || pageResult.isFirst();
		boolean last = totalElements == 0 || pageResult.isLast();
		return new CustomerProfilePageResponse(
				content,
				pageResult.getNumber(),
				pageResult.getSize(),
				totalElements,
				totalPages,
				first,
				last
		);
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
