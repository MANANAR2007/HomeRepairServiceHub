package edu.sst.homerepairservicehub.validation;

import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CustomerProfilePatchValidator
		implements ConstraintValidator<ValidCustomerProfilePatch, CustomerProfilePatchRequest> {

	@Override
	public boolean isValid(CustomerProfilePatchRequest request, ConstraintValidatorContext context) {
		if (request == null) {
			return true;
		}
		boolean valid = true;
		context.disableDefaultConstraintViolation();

		if (request.hasName() && request.getName() == null) {
			addViolation(context, "name", "Name must not be null");
			valid = false;
		}
		if (request.hasEmail() && request.getEmail() == null) {
			addViolation(context, "email", "Email must not be null");
			valid = false;
		}
		if (request.hasDescription() && request.getDescription() == null) {
			addViolation(context, "description", "Description must not be null");
			valid = false;
		}
		if (request.hasTags() && request.getTags() == null) {
			addViolation(context, "tags", "Tags must not be null");
			valid = false;
		}

		return valid;
	}

	private void addViolation(ConstraintValidatorContext context, String field, String message) {
		context.buildConstraintViolationWithTemplate(message)
				.addPropertyNode(field)
				.addConstraintViolation();
	}
}
