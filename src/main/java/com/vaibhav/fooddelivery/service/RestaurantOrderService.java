package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.dto.restaurant.RestaurantOrderDtos.RestaurantOrderResponse;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.OrderRepository;

@Service
public class RestaurantOrderService {

	private final OrderRepository orderRepository;
	private final RestaurantOwnerAccessService ownerAccessService;

	public RestaurantOrderService(OrderRepository orderRepository, RestaurantOwnerAccessService ownerAccessService) {
		this.orderRepository = orderRepository;
		this.ownerAccessService = ownerAccessService;
	}

	@Transactional(readOnly = true)
	public List<RestaurantOrderResponse> findRestaurantOrders(Long restaurantId, OrderStatus status) {
		ownerAccessService.getOwnedRestaurant(restaurantId);
		List<Order> orders = status == null
				? orderRepository.findByRestaurantId(restaurantId)
				: orderRepository.findByRestaurantIdAndStatus(restaurantId, status);
		return orders.stream()
				.map(RestaurantOrderResponse::from)
				.toList();
	}

	@Transactional
	public RestaurantOrderResponse accept(Long orderId) {
		Order order = getOwnedOrder(orderId);
		transitionPlacedOrder(order, OrderStatus.ACCEPTED);
		return RestaurantOrderResponse.from(order);
	}

	@Transactional
	public RestaurantOrderResponse reject(Long orderId) {
		Order order = getOwnedOrder(orderId);
		transitionPlacedOrder(order, OrderStatus.REJECTED);
		return RestaurantOrderResponse.from(order);
	}

	private Order getOwnedOrder(Long orderId) {
		Order order = orderRepository.findById(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
		Restaurant restaurant = ownerAccessService.getOwnedRestaurant(order.getRestaurant().getId());
		if (!order.getRestaurant().getId().equals(restaurant.getId())) {
			throw new ResourceNotFoundException("Order", orderId);
		}
		return order;
	}

	private void transitionPlacedOrder(Order order, OrderStatus targetStatus) {
		if (order.getStatus() != OrderStatus.PLACED) {
			throw new ConflictException(
					"INVALID_ORDER_STATE",
					"Order " + order.getId() + " must be PLACED before it can be " + targetStatus.name());
		}
		order.setStatus(targetStatus);
	}
}
