package com.vaibhav.fooddelivery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.model.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

	List<Review> findByRestaurantId(Long restaurantId);

	Optional<Review> findByOrderId(Long orderId);
}
