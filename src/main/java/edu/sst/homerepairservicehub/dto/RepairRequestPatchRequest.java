package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import edu.sst.homerepairservicehub.validation.ValidRepairRequestPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidRepairRequestPatch
public class RepairRequestPatchRequest {

	@TrimmedSize(min = 2, max = 100, message = "Title must be between 2 and 100 characters after trimming")
	private String title;

	@TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;

	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<@NotBlank(message = "Tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags;

	@Positive(message = "Owner ID must be a positive integer")
	private Long ownerId;

	private boolean titlePresent;
	private boolean descriptionPresent;
	private boolean tagsPresent;
	private boolean ownerIdPresent;

	@JsonCreator
	public RepairRequestPatchRequest() {
	}

	public RepairRequestPatchRequest(String title, String description, List<String> tags, Long ownerId) {
		if (title != null) {
			setTitle(title);
		}
		if (description != null) {
			setDescription(description);
		}
		if (tags != null) {
			setTags(tags);
		}
		if (ownerId != null) {
			setOwnerId(ownerId);
		}
	}

	public String getTitle() {
		return title;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setTitle(String title) {
		this.title = title;
		this.titlePresent = true;
	}

	public boolean hasTitle() {
		return titlePresent;
	}

	public String getDescription() {
		return description;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setDescription(String description) {
		this.description = description;
		this.descriptionPresent = true;
	}

	public boolean hasDescription() {
		return descriptionPresent;
	}

	public List<String> getTags() {
		return tags;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setTags(List<String> tags) {
		this.tags = tags;
		this.tagsPresent = true;
	}

	public boolean hasTags() {
		return tagsPresent;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdPresent = true;
	}

	public boolean hasOwnerId() {
		return ownerIdPresent;
	}
}
