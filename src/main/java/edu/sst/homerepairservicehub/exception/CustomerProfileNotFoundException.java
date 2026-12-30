package edu.sst.homerepairservicehub.exception;

public class CustomerProfileNotFoundException extends RuntimeException {

	public CustomerProfileNotFoundException(String message) {
		super(message);
	}

	public CustomerProfileNotFoundException(Long id) {
		super("Customer profile not found with id: " + id);
	}
}
