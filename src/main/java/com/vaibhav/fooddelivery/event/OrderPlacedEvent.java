package com.vaibhav.fooddelivery.event;

import java.math.BigDecimal;

public record OrderPlacedEvent(
		Long orderId,
		Long customerUserId,
		Long restaurantId,
		BigDecimal totalAmount) {
}
