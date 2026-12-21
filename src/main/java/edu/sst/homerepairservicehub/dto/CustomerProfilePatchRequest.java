package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class CustomerProfilePatchRequest {

	@Size(max = 255, message = "Name must be at most 255 characters")
	private String name;

	@Email(message = "Email must be valid")
	@Size(max = 255, message = "Email must be at most 255 characters")
	private String email;

	@Size(max = 1000, message = "Description must be at most 1000 characters")
	private String description;

	private List<@NotBlank(message = "Tag must not be blank") String> tags;

	public CustomerProfilePatchRequest() {
	}

	public CustomerProfilePatchRequest(String name, String email, String description, List<String> tags) {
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
		this.email = email;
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
