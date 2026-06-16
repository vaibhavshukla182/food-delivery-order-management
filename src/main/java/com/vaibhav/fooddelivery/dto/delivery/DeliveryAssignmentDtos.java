package com.vaibhav.fooddelivery.dto.delivery;

import java.math.BigDecimal;
import java.time.Instant;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;

public final class DeliveryAssignmentDtos {

	private DeliveryAssignmentDtos() {
	}

	public record DeliveryAssignmentResponse(
			Long id,
			Long orderId,
			Long restaurantId,
			String restaurantName,
			Long partnerId,
			DeliveryAssignmentStatus assignmentStatus,
			OrderStatus orderStatus,
			BigDecimal orderTotal,
			String deliveryAddress,
			Instant claimedAt,
			long version) {

		public static DeliveryAssignmentResponse from(DeliveryAssignment assignment) {
			return new DeliveryAssignmentResponse(
					assignment.getId(),
					assignment.getOrder().getId(),
					assignment.getOrder().getRestaurant().getId(),
					assignment.getOrder().getRestaurant().getName(),
					assignment.getPartner() == null ? null : assignment.getPartner().getId(),
					assignment.getStatus(),
					assignment.getOrder().getStatus(),
					assignment.getOrder().getTotalAmount(),
					assignment.getOrder().getDeliveryAddress(),
					assignment.getClaimedAt(),
					assignment.getVersion());
		}
	}
}
