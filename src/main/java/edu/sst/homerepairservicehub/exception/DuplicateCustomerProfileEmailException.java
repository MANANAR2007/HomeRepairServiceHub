package edu.sst.homerepairservicehub.exception;

public class DuplicateCustomerProfileEmailException extends RuntimeException {

	public DuplicateCustomerProfileEmailException(String email) {
		super("A customer profile with email '" + email + "' already exists");
	}

	public DuplicateCustomerProfileEmailException(String email, Throwable cause) {
		super("A customer profile with email '" + email + "' already exists", cause);
	}
}
