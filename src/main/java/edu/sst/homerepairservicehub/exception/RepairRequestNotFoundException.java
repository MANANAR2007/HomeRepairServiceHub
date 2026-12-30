package edu.sst.homerepairservicehub.exception;

public class RepairRequestNotFoundException extends RuntimeException {

	public RepairRequestNotFoundException(String message) {
		super(message);
	}

	public RepairRequestNotFoundException(Long id) {
		super("Repair request not found with id: " + id);
	}
}
