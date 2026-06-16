package com.vaibhav.fooddelivery.dto.admin;

import java.time.Instant;

import com.vaibhav.fooddelivery.domain.model.City;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CityDtos {

	private CityDtos() {
	}

	public record CreateCityRequest(
			@NotBlank
			@Size(max = 100)
			String name,

			@Size(max = 100)
			String state,

			@Size(min = 2, max = 2)
			String country) {
	}

	public record UpdateCityRequest(
			@NotBlank
			@Size(max = 100)
			String name,

			@Size(max = 100)
			String state,

			@Size(min = 2, max = 2)
			String country) {
	}

	public record CityResponse(
			Long id,
			String name,
			String state,
			String country,
			Instant createdAt,
			Instant updatedAt) {

		public static CityResponse from(City city) {
			return new CityResponse(
					city.getId(),
					city.getName(),
					city.getState(),
					city.getCountry(),
					city.getCreatedAt(),
					city.getUpdatedAt());
		}
	}
}
