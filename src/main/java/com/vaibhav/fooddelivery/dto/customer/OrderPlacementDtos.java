package com.vaibhav.fooddelivery.dto.customer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.enums.PaymentMethod;
import com.vaibhav.fooddelivery.domain.enums.PaymentStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.OrderItem;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class OrderPlacementDtos {

	private OrderPlacementDtos() {
	}

	public record PlaceOrderRequest(
			@NotNull
			Long restaurantId,

			@NotEmpty
			@Valid
			List<OrderItemRequest> items,

			@NotNull
			@Valid
			PaymentRequest payment,

			@NotBlank
			@Size(max = 255)
			String deliveryAddress) {
	}

	public record OrderItemRequest(
			@NotNull
			Long menuItemId,

			@Positive
			int quantity) {
	}

	public record PaymentRequest(
			@NotNull
			PaymentMethod method,

			@NotBlank
			String mockCardNumber) {
	}

	public record OrderResponse(
			Long id,
			Long customerUserId,
			Long restaurantId,
			OrderStatus status,
			BigDecimal totalAmount,
			PaymentStatus paymentStatus,
			String deliveryAddress,
			List<OrderItemResponse> items,
			Instant createdAt) {

		public static OrderResponse from(Order order) {
			PaymentStatus paymentStatus = order.getPayment() == null ? null : order.getPayment().getStatus();
			return new OrderResponse(
					order.getId(),
					order.getCustomer().getId(),
					order.getRestaurant().getId(),
					order.getStatus(),
					order.getTotalAmount(),
					paymentStatus,
					order.getDeliveryAddress(),
					order.getItems().stream().map(OrderItemResponse::from).toList(),
					order.getCreatedAt());
		}
	}

	public record OrderItemResponse(
			Long menuItemId,
			String menuItemName,
			BigDecimal unitPrice,
			int quantity,
			BigDecimal lineTotal) {

		public static OrderItemResponse from(OrderItem item) {
			return new OrderItemResponse(
					item.getMenuItem().getId(),
					item.getMenuItemName(),
					item.getUnitPrice(),
					item.getQuantity(),
					item.getLineTotal());
		}
	}
}
