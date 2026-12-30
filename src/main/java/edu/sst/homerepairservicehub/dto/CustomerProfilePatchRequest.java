package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.homerepairservicehub.validation.TrimmedSize;
import edu.sst.homerepairservicehub.validation.ValidCustomerProfilePatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidCustomerProfilePatch
public class CustomerProfilePatchRequest {

	@TrimmedSize(min = 2, max = 100, message = "Name must be between 2 and 100 characters after trimming")
	private String name;

	@TrimmedSize(min = 1, max = 254, message = "Email must be nonblank and at most 254 characters")
	@Email(message = "Email must be valid")
	private String email;

	@TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;

	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<@NotBlank(message = "Tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags;

	private boolean namePresent;
	private boolean emailPresent;
	private boolean descriptionPresent;
	private boolean tagsPresent;

	@JsonCreator
	public CustomerProfilePatchRequest() {
	}

	public CustomerProfilePatchRequest(String name, String email, String description, List<String> tags) {
		if (name != null) {
			setName(name);
		}
		if (email != null) {
			setEmail(email);
		}
		if (description != null) {
			setDescription(description);
		}
		if (tags != null) {
			setTags(tags);
		}
	}

	public String getName() {
		return name;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setName(String name) {
		this.name = name;
		this.namePresent = true;
	}

	public boolean hasName() {
		return namePresent;
	}

	public String getEmail() {
		return email;
	}

	@JsonSetter(nulls = Nulls.SET)
	public void setEmail(String email) {
		this.email = email != null ? email.trim() : null;
		this.emailPresent = true;
	}

	public boolean hasEmail() {
		return emailPresent;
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
}
