package com.vaibhav.fooddelivery.exception;

public class PaymentFailedException extends ApiException {

	public PaymentFailedException(String message) {
		super("PAYMENT_FAILED", message);
	}
}
