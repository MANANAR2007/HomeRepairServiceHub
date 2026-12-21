package edu.sst.homerepairservicehub.dto;

import java.util.List;

public class CustomerProfileResponse {

	private Long id;
	private String name;
	private String email;
	private String description;
	private List<String> tags;

	public CustomerProfileResponse() {
	}

	public CustomerProfileResponse(Long id, String name, String email, String description, List<String> tags) {
		this.id = id;
		this.name = name;
		this.email = email;
		this.description = description;
		this.tags = tags;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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
