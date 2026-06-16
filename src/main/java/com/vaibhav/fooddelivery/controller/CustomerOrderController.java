package com.vaibhav.fooddelivery.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.OrderResponse;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.PlaceOrderRequest;
import com.vaibhav.fooddelivery.service.OrderPlacementService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
public class CustomerOrderController {

	private final OrderPlacementService orderPlacementService;

	public CustomerOrderController(OrderPlacementService orderPlacementService) {
		this.orderPlacementService = orderPlacementService;
	}

	@PostMapping
	public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
		OrderResponse response = orderPlacementService.placeOrder(request);
		return ResponseEntity.created(URI.create("/api/v1/orders/" + response.id()))
				.body(response);
	}
}
