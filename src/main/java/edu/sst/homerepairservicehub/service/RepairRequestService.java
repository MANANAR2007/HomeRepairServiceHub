package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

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
		CustomerProfile owner = getOwnerOrThrow(request.getOwnerId());

		RepairRequest repairRequest = new RepairRequest(
				ServiceInputHelper.requireNonBlank(request.getTitle(), "Title"),
				ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"),
				ServiceInputHelper.normalizeTags(request.getTags()),
				owner
		);

		RepairRequest saved = repairRequestRepository.save(repairRequest);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<RepairRequestResponse> findAll() {
		return repairRequestRepository.findAll()
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public RepairRequestResponse findById(Long id) {
		RepairRequest repairRequest = getRepairRequestOrThrow(id);
		return toResponse(repairRequest);
	}

	@Transactional
	public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
		RepairRequest existing = getRepairRequestOrThrow(id);
		CustomerProfile owner = getOwnerOrThrow(request.getOwnerId());

		existing.setTitle(ServiceInputHelper.requireNonBlank(request.getTitle(), "Title"));
		existing.setDescription(ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"));
		existing.setTags(ServiceInputHelper.normalizeTags(request.getTags()));
		existing.setOwner(owner);

		RepairRequest saved = repairRequestRepository.save(existing);
		return toResponse(saved);
	}

	@Transactional
	public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
		RepairRequest existing = getRepairRequestOrThrow(id);

		if (request.getTitle() != null) {
			existing.setTitle(ServiceInputHelper.requireNonBlank(request.getTitle(), "Title"));
		}
		if (request.getDescription() != null) {
			existing.setDescription(ServiceInputHelper.requireNonBlank(request.getDescription(), "Description"));
		}
		if (request.getTags() != null) {
			existing.setTags(ServiceInputHelper.normalizeTags(request.getTags()));
		}
		if (request.getOwnerId() != null) {
			CustomerProfile owner = getOwnerOrThrow(request.getOwnerId());
			existing.setOwner(owner);
		}

		RepairRequest saved = repairRequestRepository.save(existing);
		return toResponse(saved);
	}

	@Transactional(readOnly = true)
	public List<RepairRequestResponse> searchByTag(String tag) {
		String trimmedTag = ServiceInputHelper.requireNonBlank(tag, "Tag");
		return repairRequestRepository.findDistinctByTag(trimmedTag)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
		if (!customerProfileRepository.existsById(ownerId)) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND,
					"Customer profile not found with id: " + ownerId
			);
		}
		return repairRequestRepository.findByOwner_Id(ownerId)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	private RepairRequest getRepairRequestOrThrow(Long id) {
		return repairRequestRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Repair request not found with id: " + id
				));
	}

	private CustomerProfile getOwnerOrThrow(Long ownerId) {
		return customerProfileRepository.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Customer profile not found with id: " + ownerId
				));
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
