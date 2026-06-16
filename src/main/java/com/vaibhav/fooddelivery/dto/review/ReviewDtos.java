package com.vaibhav.fooddelivery.dto.review;

import java.time.Instant;

import com.vaibhav.fooddelivery.domain.model.Review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public final class ReviewDtos {

	private ReviewDtos() {
	}

	public record CreateReviewRequest(
			@Min(1)
			@Max(5)
			short rating,

			@Size(max = 2000)
			String comment) {
	}

	public record ReviewResponse(
			Long id,
			Long orderId,
			Long customerUserId,
			Long restaurantId,
			short rating,
			String comment,
			Instant createdAt,
			Instant updatedAt) {

		public static ReviewResponse from(Review review) {
			return new ReviewResponse(
					review.getId(),
					review.getOrder().getId(),
					review.getCustomer().getId(),
					review.getRestaurant().getId(),
					review.getRating(),
					review.getComment(),
					review.getCreatedAt(),
					review.getUpdatedAt());
		}
	}
}
