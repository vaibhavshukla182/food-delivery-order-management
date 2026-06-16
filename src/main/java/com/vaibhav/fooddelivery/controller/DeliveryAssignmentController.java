package com.vaibhav.fooddelivery.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.delivery.DeliveryAssignmentDtos.DeliveryAssignmentResponse;
import com.vaibhav.fooddelivery.service.DeliveryAssignmentService;

@RestController
@RequestMapping("/api/v1")
public class DeliveryAssignmentController {

	private final DeliveryAssignmentService deliveryAssignmentService;

	public DeliveryAssignmentController(DeliveryAssignmentService deliveryAssignmentService) {
		this.deliveryAssignmentService = deliveryAssignmentService;
	}

	@GetMapping("/delivery/available")
	public List<DeliveryAssignmentResponse> findAvailableAssignments() {
		return deliveryAssignmentService.findAvailableAssignments();
	}

	@PostMapping("/delivery/assignments/{assignmentId}/claim")
	public DeliveryAssignmentResponse claim(@PathVariable Long assignmentId) {
		return deliveryAssignmentService.claim(assignmentId);
	}

	@PostMapping("/orders/{orderId}/delivered")
	public DeliveryAssignmentResponse markDelivered(@PathVariable Long orderId) {
		return deliveryAssignmentService.markDelivered(orderId);
	}
}
