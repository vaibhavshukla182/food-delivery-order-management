package com.vaibhav.fooddelivery.payment;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.vaibhav.fooddelivery.domain.enums.PaymentMethod;

@Component
public class MockPaymentGateway {

	public PaymentResult charge(PaymentMethod method, String mockCardNumber, BigDecimal amount) {
		if (mockCardNumber != null && mockCardNumber.endsWith("0000")) {
			return PaymentResult.failed("Mock card was declined");
		}
		return PaymentResult.captured("mock_" + UUID.randomUUID());
	}

	public record PaymentResult(boolean captured, String gatewayReference, String failureReason) {

		static PaymentResult captured(String gatewayReference) {
			return new PaymentResult(true, gatewayReference, null);
		}

		static PaymentResult failed(String failureReason) {
			return new PaymentResult(false, null, failureReason);
		}
	}
}
