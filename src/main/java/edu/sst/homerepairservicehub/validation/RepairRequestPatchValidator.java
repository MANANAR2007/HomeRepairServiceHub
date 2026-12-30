package edu.sst.homerepairservicehub.validation;

import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RepairRequestPatchValidator
		implements ConstraintValidator<ValidRepairRequestPatch, RepairRequestPatchRequest> {

	@Override
	public boolean isValid(RepairRequestPatchRequest request, ConstraintValidatorContext context) {
		if (request == null) {
			return true;
		}
		boolean valid = true;
		context.disableDefaultConstraintViolation();

		if (request.hasTitle() && request.getTitle() == null) {
			addViolation(context, "title", "Title must not be null");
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
		if (request.hasOwnerId() && request.getOwnerId() == null) {
			addViolation(context, "ownerId", "Owner ID must not be null");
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
