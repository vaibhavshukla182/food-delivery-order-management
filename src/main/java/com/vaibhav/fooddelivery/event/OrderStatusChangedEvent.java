package com.vaibhav.fooddelivery.event;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;

public record OrderStatusChangedEvent(
		Long orderId,
		Long customerUserId,
		Long restaurantId,
		OrderStatus previousStatus,
		OrderStatus newStatus) {
}
