package com.vaibhav.fooddelivery.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.dto.restaurant.RestaurantOrderDtos.RestaurantOrderResponse;
import com.vaibhav.fooddelivery.service.RestaurantOrderService;

@RestController
@RequestMapping("/api/v1")
public class RestaurantOrderController {

	private final RestaurantOrderService restaurantOrderService;

	public RestaurantOrderController(RestaurantOrderService restaurantOrderService) {
		this.restaurantOrderService = restaurantOrderService;
	}

	@GetMapping("/restaurants/{restaurantId}/orders")
	public List<RestaurantOrderResponse> findRestaurantOrders(
			@PathVariable Long restaurantId,
			@RequestParam(required = false) OrderStatus status) {
		return restaurantOrderService.findRestaurantOrders(restaurantId, status);
	}

	@PostMapping("/orders/{orderId}/accept")
	public RestaurantOrderResponse accept(@PathVariable Long orderId) {
		return restaurantOrderService.accept(orderId);
	}

	@PostMapping("/orders/{orderId}/reject")
	public RestaurantOrderResponse reject(@PathVariable Long orderId) {
		return restaurantOrderService.reject(orderId);
	}

	@PostMapping("/orders/{orderId}/preparing")
	public RestaurantOrderResponse markPreparing(@PathVariable Long orderId) {
		return restaurantOrderService.markPreparing(orderId);
	}
}
