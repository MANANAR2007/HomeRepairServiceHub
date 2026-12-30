package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class RepairRequestReplaceRequest {

	@NotBlank(message = "Title is required")
	@TrimmedSize(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
	private String title;

	@NotBlank(message = "Description is required")
	@TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;

	@NotNull(message = "Tags array is required")
	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<@NotBlank(message = "Tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags;

	@NotNull(message = "Owner ID is required")
	@Positive(message = "Owner ID must be a positive integer")
	private Long ownerId;

	public RepairRequestReplaceRequest() {
	}

	public RepairRequestReplaceRequest(String title, String description, List<String> tags, Long ownerId) {
		this.title = title;
		this.description = description;
		this.tags = tags;
		this.ownerId = ownerId;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
	}
}
