package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.Review;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.review.ReviewDtos.CreateReviewRequest;
import com.vaibhav.fooddelivery.dto.review.ReviewDtos.ReviewResponse;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.ReviewRepository;

@Service
public class ReviewService {

	private final CustomerAccessService customerAccessService;
	private final OrderRepository orderRepository;
	private final RestaurantRepository restaurantRepository;
	private final ReviewRepository reviewRepository;

	public ReviewService(
			CustomerAccessService customerAccessService,
			OrderRepository orderRepository,
			RestaurantRepository restaurantRepository,
			ReviewRepository reviewRepository) {
		this.customerAccessService = customerAccessService;
		this.orderRepository = orderRepository;
		this.restaurantRepository = restaurantRepository;
		this.reviewRepository = reviewRepository;
	}

	@Transactional
	public ReviewResponse createReview(Long orderId, CreateReviewRequest request) {
		User customer = customerAccessService.getCurrentCustomer();
		Order order = orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

		if (!order.getCustomer().getId().equals(customer.getId())) {
			throw new AccessDeniedException("You can only review your own orders");
		}
		if (order.getStatus() != OrderStatus.DELIVERED) {
			throw new ConflictException(
					"ORDER_NOT_DELIVERED",
					"Order " + orderId + " must be DELIVERED before it can be reviewed");
		}
		reviewRepository.findByOrderId(orderId).ifPresent(existing -> {
			throw new ConflictException(
					"REVIEW_ALREADY_EXISTS",
					"Order " + orderId + " already has a review");
		});

		Review review = new Review();
		review.setOrder(order);
		review.setCustomer(customer);
		review.setRestaurant(order.getRestaurant());
		review.setRating(request.rating());
		review.setComment(request.comment());
		return ReviewResponse.from(reviewRepository.save(review));
	}

	@Transactional(readOnly = true)
	public List<ReviewResponse> findRestaurantReviews(Long restaurantId) {
		Restaurant restaurant = restaurantRepository.findById(restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
		return reviewRepository.findByRestaurantId(restaurant.getId()).stream()
				.map(ReviewResponse::from)
				.toList();
	}
}
