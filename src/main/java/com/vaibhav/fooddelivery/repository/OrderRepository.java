package com.vaibhav.fooddelivery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findByCustomerId(Long customerId);

	List<Order> findByRestaurantIdAndStatus(Long restaurantId, OrderStatus status);

	List<Order> findByRestaurantId(Long restaurantId);

	Optional<Order> findByIdempotencyKey(String idempotencyKey);
}
