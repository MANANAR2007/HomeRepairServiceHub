package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class RepairRequestService {

	private final RepairRequestRepository repairRequestRepository;
	private final CustomerProfileRepository customerProfileRepository;

	public RepairRequestService(
			RepairRequestRepository repairRequestRepository,
			CustomerProfileRepository customerProfileRepository
	) {
		this.repairRequestRepository = repairRequestRepository;
		this.customerProfileRepository = customerProfileRepository;
	}

	@Transactional
	public RepairRequestResponse create(RepairRequestCreateRequest request) {
		String title = ServiceInputHelper.requireTrimmedLength(
				request.getTitle(),
				"Title",
				ServiceInputHelper.MIN_TEXT_LENGTH,
				ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
		);
		String description = ServiceInputHelper.requireTrimmedLength(
				request.getDescription(),
				"Description",
				ServiceInputHelper.MIN_DESCRIPTION_LENGTH,
				ServiceInputHelper.MAX_DESCRIPTION_LENGTH
		);
		Set<String> tags = ServiceInputHelper.normalizeTags(request.getTags());
		Long ownerId = ServiceInputHelper.requirePositiveId(request.getOwnerId(), "Owner ID");
		CustomerProfile owner = getOwnerOrThrow(ownerId);

		RepairRequest repairRequest = new RepairRequest(title, description, tags, owner);
		RepairRequest saved = repairRequestRepository.saveAndFlush(repairRequest);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public RepairRequestPageResponse findAll(int page, int size) {
		Pageable pageable = ServiceInputHelper.buildPageable(page, size);
		Page<RepairRequest> result = repairRequestRepository.findAll(pageable);
		return toPageResponse(result);
	}

	@Transactional(readOnly = true)
	public RepairRequestResponse findById(Long id) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		RepairRequest repairRequest = getRepairRequestOrThrow(id);
		return toResponse(repairRequest);
	}

	@Transactional
	public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		RepairRequest existing = getRepairRequestOrThrow(id);

		String title = ServiceInputHelper.requireTrimmedLength(
				request.getTitle(),
				"Title",
				ServiceInputHelper.MIN_TEXT_LENGTH,
				ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
		);
		String description = ServiceInputHelper.requireTrimmedLength(
				request.getDescription(),
				"Description",
				ServiceInputHelper.MIN_DESCRIPTION_LENGTH,
				ServiceInputHelper.MAX_DESCRIPTION_LENGTH
		);
		Set<String> tags = ServiceInputHelper.normalizeTags(request.getTags());
		Long ownerId = ServiceInputHelper.requirePositiveId(request.getOwnerId(), "Owner ID");
		CustomerProfile owner = getOwnerOrThrow(ownerId);

		existing.setTitle(title);
		existing.setDescription(description);
		existing.setTags(tags);
		existing.setOwner(owner);

		RepairRequest saved = repairRequestRepository.saveAndFlush(existing);
		return toResponse(saved);
	}

	@Transactional
	public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
		ServiceInputHelper.requirePositiveId(id, "ID");
		RepairRequest existing = getRepairRequestOrThrow(id);

		String nextTitle = null;
		if (request.hasTitle()) {
			nextTitle = ServiceInputHelper.requireTrimmedLength(
					request.getTitle(),
					"Title",
					ServiceInputHelper.MIN_TEXT_LENGTH,
					ServiceInputHelper.MAX_NAME_OR_TITLE_LENGTH
			);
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

		CustomerProfile nextOwner = null;
		if (request.hasOwnerId()) {
			Long ownerId = ServiceInputHelper.requirePositiveId(request.getOwnerId(), "Owner ID");
			nextOwner = getOwnerOrThrow(ownerId);
		}

		if (nextTitle != null) {
			existing.setTitle(nextTitle);
		}
		if (nextDescription != null) {
			existing.setDescription(nextDescription);
		}
		if (nextTags != null) {
			existing.setTags(nextTags);
		}
		if (nextOwner != null) {
			existing.setOwner(nextOwner);
		}

		RepairRequest saved = repairRequestRepository.saveAndFlush(existing);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public RepairRequestPageResponse searchByTag(String tag, int page, int size) {
		String trimmedTag = ServiceInputHelper.requireTrimmedLength(
				tag,
				"Tag",
				ServiceInputHelper.MIN_TAG_LENGTH,
				ServiceInputHelper.MAX_TAG_LENGTH
		);
		Pageable pageable = ServiceInputHelper.buildPageable(page, size);
		Page<RepairRequest> result = repairRequestRepository.findDistinctByTag(trimmedTag, pageable);
		return toPageResponse(result);
	}

	@Transactional(readOnly = true)
	public RepairRequestPageResponse findByOwnerId(Long ownerId, int page, int size) {
		ServiceInputHelper.requirePositiveId(ownerId, "Owner ID");
		Pageable pageable = ServiceInputHelper.buildPageable(page, size);
		if (!customerProfileRepository.existsById(ownerId)) {
			throw new CustomerProfileNotFoundException(ownerId);
		}
		Page<RepairRequest> result = repairRequestRepository.findByOwner_Id(ownerId, pageable);
		return toPageResponse(result);
	}

	private RepairRequest getRepairRequestOrThrow(Long id) {
		return repairRequestRepository.findById(id)
				.orElseThrow(() -> new RepairRequestNotFoundException(id));
	}

	private CustomerProfile getOwnerOrThrow(Long ownerId) {
		return customerProfileRepository.findById(ownerId)
				.orElseThrow(() -> new CustomerProfileNotFoundException(ownerId));
	}

	private RepairRequestPageResponse toPageResponse(Page<RepairRequest> pageResult) {
		List<RepairRequestResponse> content = pageResult.getContent()
				.stream()
				.map(this::toResponse)
				.toList();
		long totalElements = pageResult.getTotalElements();
		int totalPages = totalElements == 0 ? 0 : pageResult.getTotalPages();
		boolean first = totalElements == 0 || pageResult.isFirst();
		boolean last = totalElements == 0 || pageResult.isLast();
		return new RepairRequestPageResponse(
				content,
				pageResult.getNumber(),
				pageResult.getSize(),
				totalElements,
				totalPages,
				first,
				last
		);
	}

	private RepairRequestResponse toResponse(RepairRequest repairRequest) {
		return new RepairRequestResponse(
				repairRequest.getId(),
				repairRequest.getTitle(),
				repairRequest.getDescription(),
				new ArrayList<>(repairRequest.getTags()),
				repairRequest.getOwner().getId()
		);
	}
}
