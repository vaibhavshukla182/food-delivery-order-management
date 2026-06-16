package com.vaibhav.fooddelivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.Review;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.review.ReviewDtos.CreateReviewRequest;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.ReviewRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

	@Mock
	private CustomerAccessService customerAccessService;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private RestaurantRepository restaurantRepository;

	@Mock
	private ReviewRepository reviewRepository;

	private ReviewService reviewService;
	private User customer;
	private Restaurant restaurant;

	@BeforeEach
	void setUp() {
		reviewService = new ReviewService(
				customerAccessService,
				orderRepository,
				restaurantRepository,
				reviewRepository);

		customer = new User();
		customer.setId(1L);

		restaurant = new Restaurant();
		restaurant.setId(2L);
	}

	@Test
	void rejectsReviewForNonDeliveredOrder() {
		Order order = order(OrderStatus.OUT_FOR_DELIVERY);
		when(customerAccessService.getCurrentCustomer()).thenReturn(customer);
		when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

		assertThatThrownBy(() -> reviewService.createReview(order.getId(), new CreateReviewRequest((short) 5, "Great")))
				.isInstanceOf(ConflictException.class)
				.extracting("code")
				.isEqualTo("ORDER_NOT_DELIVERED");

		verify(reviewRepository, never()).save(any(Review.class));
	}

	@Test
	void rejectsDuplicateReviewForOrder() {
		Order order = order(OrderStatus.DELIVERED);
		when(customerAccessService.getCurrentCustomer()).thenReturn(customer);
		when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
		when(reviewRepository.findByOrderId(order.getId())).thenReturn(Optional.of(new Review()));

		assertThatThrownBy(() -> reviewService.createReview(order.getId(), new CreateReviewRequest((short) 5, "Great")))
				.isInstanceOf(ConflictException.class)
				.extracting("code")
				.isEqualTo("REVIEW_ALREADY_EXISTS");

		verify(reviewRepository, never()).save(any(Review.class));
	}

	@Test
	void ratingMustBeBetweenOneAndFive() {
		try (ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory()) {
			Validator validator = validatorFactory.getValidator();

			Set<ConstraintViolation<CreateReviewRequest>> highViolations =
					validator.validate(new CreateReviewRequest((short) 6, "Too high"));
			Set<ConstraintViolation<CreateReviewRequest>> lowViolations =
					validator.validate(new CreateReviewRequest((short) 0, "Too low"));
			Set<ConstraintViolation<CreateReviewRequest>> validViolations =
					validator.validate(new CreateReviewRequest((short) 5, "Valid"));

			assertThat(highViolations).anyMatch(violation -> violation.getPropertyPath().toString().equals("rating"));
			assertThat(lowViolations).anyMatch(violation -> violation.getPropertyPath().toString().equals("rating"));
			assertThat(validViolations).isEmpty();
		}
	}

	private Order order(OrderStatus status) {
		Order order = new Order();
		order.setId(10L);
		order.setCustomer(customer);
		order.setRestaurant(restaurant);
		order.setStatus(status);
		return order;
	}
}
