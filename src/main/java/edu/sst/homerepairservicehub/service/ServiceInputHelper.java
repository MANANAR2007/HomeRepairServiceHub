package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class ServiceInputHelper {

	static final int MIN_TEXT_LENGTH = 2;
	static final int MAX_NAME_OR_TITLE_LENGTH = 100;
	static final int MAX_EMAIL_LENGTH = 254;
	static final int MIN_DESCRIPTION_LENGTH = 5;
	static final int MAX_DESCRIPTION_LENGTH = 1000;
	static final int MAX_TAGS = 10;
	static final int MIN_TAG_LENGTH = 1;
	static final int MAX_TAG_LENGTH = 40;
	static final int MIN_PAGE = 0;
	static final int MIN_PAGE_SIZE = 1;
	static final int MAX_PAGE_SIZE = 100;

	private ServiceInputHelper() {
	}

	static String requireTrimmedLength(String value, String fieldName, int min, int max) {
		if (value == null) {
			throw new InvalidRequestException(fieldName + " must not be null");
		}
		String trimmed = value.trim();
		if (trimmed.isEmpty()) {
			throw new InvalidRequestException(fieldName + " must not be blank");
		}
		if (trimmed.length() < min || trimmed.length() > max) {
			throw new InvalidRequestException(
					fieldName + " must be between " + min + " and " + max + " characters after trimming"
			);
		}
		return trimmed;
	}

	static String requireTrimmedEmail(String value) {
		if (value == null) {
			throw new InvalidRequestException("Email must not be null");
		}
		String trimmed = value.trim();
		if (trimmed.isEmpty()) {
			throw new InvalidRequestException("Email must not be blank");
		}
		if (trimmed.length() > MAX_EMAIL_LENGTH) {
			throw new InvalidRequestException("Email must be at most " + MAX_EMAIL_LENGTH + " characters");
		}
		return trimmed;
	}

	static Set<String> normalizeTags(List<String> tags) {
		if (tags == null) {
			throw new InvalidRequestException("Tags array is required");
		}
		if (tags.size() > MAX_TAGS) {
			throw new InvalidRequestException("At most " + MAX_TAGS + " tags are allowed");
		}
		Set<String> normalized = new LinkedHashSet<>();
		for (String tag : tags) {
			String trimmed = requireTrimmedLength(tag, "Tag", MIN_TAG_LENGTH, MAX_TAG_LENGTH);
			normalized.add(trimmed);
		}
		return normalized;
	}

	static Long requirePositiveId(Long id, String fieldName) {
		if (id == null || id <= 0) {
			throw new InvalidRequestException(fieldName + " must be a positive integer");
		}
		return id;
	}

	static Pageable buildPageable(int page, int size) {
		if (page < MIN_PAGE) {
			throw new InvalidRequestException("Page must be 0 or greater");
		}
		if (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
			throw new InvalidRequestException(
					"Size must be between " + MIN_PAGE_SIZE + " and " + MAX_PAGE_SIZE
			);
		}
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}
}
