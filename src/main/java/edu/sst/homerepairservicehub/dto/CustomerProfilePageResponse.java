package edu.sst.homerepairservicehub.dto;

import java.util.List;

public class CustomerProfilePageResponse {

	private List<CustomerProfileResponse> content;
	private Integer page;
	private Integer size;
	private Long totalElements;
	private Integer totalPages;
	private Boolean first;
	private Boolean last;

	public CustomerProfilePageResponse() {
	}

	public CustomerProfilePageResponse(
			List<CustomerProfileResponse> content,
			Integer page,
			Integer size,
			Long totalElements,
			Integer totalPages,
			Boolean first,
			Boolean last
	) {
		this.content = content;
		this.page = page;
		this.size = size;
		this.totalElements = totalElements;
		this.totalPages = totalPages;
		this.first = first;
		this.last = last;
	}

	public List<CustomerProfileResponse> getContent() {
		return content;
	}

	public void setContent(List<CustomerProfileResponse> content) {
		this.content = content;
	}

	public Integer getPage() {
		return page;
	}

	public void setPage(Integer page) {
		this.page = page;
	}

	public Integer getSize() {
		return size;
	}

	public void setSize(Integer size) {
		this.size = size;
	}

	public Long getTotalElements() {
		return totalElements;
	}

	public void setTotalElements(Long totalElements) {
		this.totalElements = totalElements;
	}

	public Integer getTotalPages() {
		return totalPages;
	}

	public void setTotalPages(Integer totalPages) {
		this.totalPages = totalPages;
	}

	public Boolean getFirst() {
		return first;
	}

	public void setFirst(Boolean first) {
		this.first = first;
	}

	public Boolean getLast() {
		return last;
	}

	public void setLast(Boolean last) {
		this.last = last;
	}
}
