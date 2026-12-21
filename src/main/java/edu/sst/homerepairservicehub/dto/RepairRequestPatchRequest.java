package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class RepairRequestPatchRequest {

	@Size(max = 255, message = "Title must be at most 255 characters")
	private String title;

	@Size(max = 2000, message = "Description must be at most 2000 characters")
	private String description;

	private List<@NotBlank(message = "Tag must not be blank") String> tags;

	private Long ownerId;

	public RepairRequestPatchRequest() {
	}

	public RepairRequestPatchRequest(String title, String description, List<String> tags, Long ownerId) {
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
