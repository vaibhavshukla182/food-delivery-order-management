package com.vaibhav.fooddelivery.dto.admin;

import java.time.Instant;

import com.vaibhav.fooddelivery.domain.model.Restaurant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class RestaurantDtos {

	private RestaurantDtos() {
	}

	public record CreateRestaurantRequest(
			@NotNull
			Long cityId,

			@NotNull
			Long ownerUserId,

			@NotBlank
			@Size(max = 150)
			String name,

			@Size(max = 255)
			String address) {
	}

	public record UpdateRestaurantRequest(
			@NotNull
			Long cityId,

			@NotNull
			Long ownerUserId,

			@NotBlank
			@Size(max = 150)
			String name,

			@Size(max = 255)
			String address,

			boolean active) {
	}

	public record RestaurantResponse(
			Long id,
			Long cityId,
			Long ownerUserId,
			String name,
			String address,
			boolean active,
			Instant createdAt,
			Instant updatedAt) {

		public static RestaurantResponse from(Restaurant restaurant) {
			return new RestaurantResponse(
					restaurant.getId(),
					restaurant.getCity().getId(),
					restaurant.getOwner().getId(),
					restaurant.getName(),
					restaurant.getAddress(),
					restaurant.isActive(),
					restaurant.getCreatedAt(),
					restaurant.getUpdatedAt());
		}
	}
}
