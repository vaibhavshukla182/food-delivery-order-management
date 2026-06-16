package com.vaibhav.fooddelivery.dto.admin;

import java.time.Instant;

import com.vaibhav.fooddelivery.domain.enums.VehicleType;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;

import jakarta.validation.constraints.NotNull;

public final class DeliveryPartnerDtos {

	private DeliveryPartnerDtos() {
	}

	public record CreateDeliveryPartnerRequest(
			@NotNull
			Long userId,

			@NotNull
			Long cityId,

			@NotNull
			VehicleType vehicleType) {
	}

	public record UpdateDeliveryPartnerRequest(
			@NotNull
			Long userId,

			@NotNull
			Long cityId,

			@NotNull
			VehicleType vehicleType,

			boolean active) {
	}

	public record DeliveryPartnerResponse(
			Long id,
			Long userId,
			Long cityId,
			VehicleType vehicleType,
			boolean active,
			Instant createdAt,
			Instant updatedAt) {

		public static DeliveryPartnerResponse from(DeliveryPartner partner) {
			return new DeliveryPartnerResponse(
					partner.getId(),
					partner.getUser().getId(),
					partner.getCity().getId(),
					partner.getVehicleType(),
					partner.isActive(),
					partner.getCreatedAt(),
					partner.getUpdatedAt());
		}
	}
}
