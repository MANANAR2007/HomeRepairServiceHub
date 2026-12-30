package edu.sst.homerepairservicehub.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TrimmedSizeValidator implements ConstraintValidator<TrimmedSize, String> {

	private int min;
	private int max;

	@Override
	public void initialize(TrimmedSize annotation) {
		this.min = annotation.min();
		this.max = annotation.max();
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		int trimmedLength = value.trim().length();
		return trimmedLength >= min && trimmedLength <= max;
	}
}
