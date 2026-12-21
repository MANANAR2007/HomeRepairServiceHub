package edu.sst.homerepairservicehub.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class ServiceInputHelper {

	private ServiceInputHelper() {
	}

	static String requireNonBlank(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
		}
		return value.trim();
	}

	static Set<String> normalizeTags(List<String> tags) {
		if (tags == null || tags.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one tag is required");
		}
		Set<String> normalized = new LinkedHashSet<>();
		for (String tag : tags) {
			if (tag == null || tag.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not be blank");
			}
			normalized.add(tag.trim());
		}
		return normalized;
	}
}
