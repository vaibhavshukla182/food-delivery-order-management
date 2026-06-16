package com.vaibhav.fooddelivery.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.review.ReviewDtos.CreateReviewRequest;
import com.vaibhav.fooddelivery.dto.review.ReviewDtos.ReviewResponse;
import com.vaibhav.fooddelivery.service.ReviewService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {

	private final ReviewService reviewService;

	public ReviewController(ReviewService reviewService) {
		this.reviewService = reviewService;
	}

	@PostMapping("/orders/{orderId}/review")
	public ResponseEntity<ReviewResponse> createReview(
			@PathVariable Long orderId,
			@Valid @RequestBody CreateReviewRequest request) {
		ReviewResponse response = reviewService.createReview(orderId, request);
		return ResponseEntity.created(URI.create("/api/v1/orders/" + orderId + "/review"))
				.body(response);
	}

	@GetMapping("/restaurants/{restaurantId}/reviews")
	public List<ReviewResponse> findRestaurantReviews(@PathVariable Long restaurantId) {
		return reviewService.findRestaurantReviews(restaurantId);
	}
}
