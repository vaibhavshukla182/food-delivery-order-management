package com.vaibhav.fooddelivery.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.dto.delivery.DeliveryAssignmentDtos.DeliveryAssignmentResponse;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.DeliveryAssignmentRepository;

@Service
public class DeliveryAssignmentService {

	private final DeliveryAssignmentRepository deliveryAssignmentRepository;
	private final OrderLifecycleService orderLifecycleService;
	private final DeliveryPartnerAccessService partnerAccessService;

	public DeliveryAssignmentService(
			DeliveryAssignmentRepository deliveryAssignmentRepository,
			OrderLifecycleService orderLifecycleService,
			DeliveryPartnerAccessService partnerAccessService) {
		this.deliveryAssignmentRepository = deliveryAssignmentRepository;
		this.orderLifecycleService = orderLifecycleService;
		this.partnerAccessService = partnerAccessService;
	}

	@Transactional(readOnly = true)
	public List<DeliveryAssignmentResponse> findAvailableAssignments() {
		DeliveryPartner partner = partnerAccessService.getCurrentPartner();
		return deliveryAssignmentRepository.findAvailableByCity(
						partner.getCity().getId(),
						DeliveryAssignmentStatus.OPEN)
				.stream()
				.map(DeliveryAssignmentResponse::from)
				.toList();
	}

	@Transactional
	public DeliveryAssignmentResponse claim(Long assignmentId) {
		DeliveryPartner partner = partnerAccessService.getCurrentPartner();
		int updatedRows = deliveryAssignmentRepository.claimOpenAssignment(
				assignmentId,
				partner,
				DeliveryAssignmentStatus.OPEN,
				DeliveryAssignmentStatus.CLAIMED,
				Instant.now());

		DeliveryAssignment assignment = deliveryAssignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new ResourceNotFoundException("Delivery assignment", assignmentId));
		if (updatedRows == 0) {
			throw new ConflictException(
					"ASSIGNMENT_ALREADY_TAKEN",
					"Delivery assignment " + assignmentId + " has already been claimed");
		}
		orderLifecycleService.transition(assignment.getOrder(), OrderStatus.OUT_FOR_DELIVERY);
		return DeliveryAssignmentResponse.from(assignment);
	}

	@Transactional
	public DeliveryAssignmentResponse markDelivered(Long orderId) {
		DeliveryPartner partner = partnerAccessService.getCurrentPartner();
		DeliveryAssignment assignment = deliveryAssignmentRepository.findByOrderId(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Delivery assignment for order", orderId));

		if (assignment.getStatus() != DeliveryAssignmentStatus.CLAIMED
				|| assignment.getPartner() == null
				|| !assignment.getPartner().getId().equals(partner.getId())) {
			throw new ConflictException(
					"ASSIGNMENT_NOT_CLAIMED_BY_PARTNER",
					"Order " + orderId + " is not assigned to the current delivery partner");
		}

		orderLifecycleService.transition(assignment.getOrder(), OrderStatus.DELIVERED);
		return DeliveryAssignmentResponse.from(assignment);
	}
}
