package edu.sst.homerepairservicehub.dto;

import edu.sst.homerepairservicehub.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class CustomerProfileReplaceRequest {

	@NotBlank(message = "Name is required")
	@TrimmedSize(min = 2, max = 100, message = "Name must be between 2 and 100 characters after trimming")
	private String name;

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 254, message = "Email must be at most 254 characters")
	private String email;

	@NotBlank(message = "Description is required")
	@TrimmedSize(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters after trimming")
	private String description;

	@NotNull(message = "Tags array is required")
	@Size(max = 10, message = "At most 10 tags are allowed")
	private List<@NotBlank(message = "Tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "Each tag must be between 1 and 40 characters after trimming") String> tags;

	public CustomerProfileReplaceRequest() {
	}

	public CustomerProfileReplaceRequest(String name, String email, String description, List<String> tags) {
		this.name = name;
		this.email = email;
		this.description = description;
		this.tags = tags;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email != null ? email.trim() : null;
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
}
