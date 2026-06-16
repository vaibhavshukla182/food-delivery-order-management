package com.vaibhav.fooddelivery.exception;

public class ResourceNotFoundException extends ApiException {

	public ResourceNotFoundException(String resourceName, Long id) {
		super("RESOURCE_NOT_FOUND", resourceName + " with id " + id + " was not found");
	}
}
