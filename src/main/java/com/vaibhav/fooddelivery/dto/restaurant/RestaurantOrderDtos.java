package com.vaibhav.fooddelivery.dto.restaurant;

import java.math.BigDecimal;
import java.time.Instant;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;

public final class RestaurantOrderDtos {

	private RestaurantOrderDtos() {
	}

	public record RestaurantOrderResponse(
			Long id,
			Long customerUserId,
			Long restaurantId,
			OrderStatus status,
			BigDecimal totalAmount,
			String deliveryAddress,
			Instant createdAt,
			Instant updatedAt) {

		public static RestaurantOrderResponse from(Order order) {
			return new RestaurantOrderResponse(
					order.getId(),
					order.getCustomer().getId(),
					order.getRestaurant().getId(),
					order.getStatus(),
					order.getTotalAmount(),
					order.getDeliveryAddress(),
					order.getCreatedAt(),
					order.getUpdatedAt());
		}
	}
}
