package com.vaibhav.fooddelivery.exception;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
		String code,
		String message,
		Map<String, Object> details,
		Instant timestamp) {

	public static ApiErrorResponse of(String code, String message) {
		return new ApiErrorResponse(code, message, null, Instant.now());
	}

	public static ApiErrorResponse of(String code, String message, Map<String, Object> details) {
		return new ApiErrorResponse(code, message, details, Instant.now());
	}
}
