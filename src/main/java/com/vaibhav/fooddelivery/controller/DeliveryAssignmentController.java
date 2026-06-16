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
@RequestMapping("/api/v1/delivery")
public class DeliveryAssignmentController {

	private final DeliveryAssignmentService deliveryAssignmentService;

	public DeliveryAssignmentController(DeliveryAssignmentService deliveryAssignmentService) {
		this.deliveryAssignmentService = deliveryAssignmentService;
	}

	@GetMapping("/available")
	public List<DeliveryAssignmentResponse> findAvailableAssignments() {
		return deliveryAssignmentService.findAvailableAssignments();
	}

	@PostMapping("/assignments/{assignmentId}/claim")
	public DeliveryAssignmentResponse claim(@PathVariable Long assignmentId) {
		return deliveryAssignmentService.claim(assignmentId);
	}
}
