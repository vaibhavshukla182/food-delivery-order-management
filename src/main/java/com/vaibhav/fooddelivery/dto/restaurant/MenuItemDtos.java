package com.vaibhav.fooddelivery.dto.restaurant;

import java.math.BigDecimal;
import java.time.Instant;

import com.vaibhav.fooddelivery.domain.model.MenuItem;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public final class MenuItemDtos {

	private MenuItemDtos() {
	}

	public record CreateMenuItemRequest(
			@NotBlank
			@Size(max = 150)
			String name,

			String description,

			@NotNull
			@PositiveOrZero
			BigDecimal price,

			@Min(0)
			int stockQuantity,

			boolean available) {
	}

	public record UpdateMenuItemRequest(
			@NotBlank
			@Size(max = 150)
			String name,

			String description,

			@NotNull
			@PositiveOrZero
			BigDecimal price,

			@Min(0)
			int stockQuantity,

			boolean available) {
	}

	public record MenuItemResponse(
			Long id,
			Long restaurantId,
			String name,
			String description,
			BigDecimal price,
			int stockQuantity,
			boolean available,
			long version,
			Instant createdAt,
			Instant updatedAt) {

		public static MenuItemResponse from(MenuItem item) {
			return new MenuItemResponse(
					item.getId(),
					item.getRestaurant().getId(),
					item.getName(),
					item.getDescription(),
					item.getPrice(),
					item.getStockQuantity(),
					item.isAvailable(),
					item.getVersion(),
					item.getCreatedAt(),
					item.getUpdatedAt());
		}
	}
}
