package com.vaibhav.fooddelivery.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.repository.DeliveryAssignmentRepository;

@ExtendWith(MockitoExtension.class)
class DeliveryAssignmentServiceTest {

	@Mock
	private DeliveryAssignmentRepository deliveryAssignmentRepository;

	@Mock
	private OrderLifecycleService orderLifecycleService;

	@Mock
	private DeliveryPartnerAccessService partnerAccessService;

	private DeliveryAssignmentService deliveryAssignmentService;
	private DeliveryPartner partner;
	private DeliveryAssignment assignment;

	@BeforeEach
	void setUp() {
		deliveryAssignmentService = new DeliveryAssignmentService(
				deliveryAssignmentRepository,
				orderLifecycleService,
				partnerAccessService);

		partner = new DeliveryPartner();
		partner.setId(7L);

		Order order = new Order();
		order.setId(20L);
		order.setStatus(OrderStatus.PREPARING);

		assignment = new DeliveryAssignment();
		assignment.setId(10L);
		assignment.setOrder(order);
		assignment.setStatus(DeliveryAssignmentStatus.CLAIMED);
	}

	@Test
	void claimReturnsConflictWhenAssignmentAlreadyTaken() {
		when(partnerAccessService.getCurrentPartner()).thenReturn(partner);
		when(deliveryAssignmentRepository.claimOpenAssignment(
				eq(assignment.getId()),
				eq(partner),
				eq(DeliveryAssignmentStatus.OPEN),
				eq(DeliveryAssignmentStatus.CLAIMED),
				any()))
				.thenReturn(0);
		when(deliveryAssignmentRepository.findById(assignment.getId())).thenReturn(Optional.of(assignment));

		assertThatThrownBy(() -> deliveryAssignmentService.claim(assignment.getId()))
				.isInstanceOf(ConflictException.class)
				.extracting("code")
				.isEqualTo("ASSIGNMENT_ALREADY_TAKEN");

		verify(orderLifecycleService, never()).transition(any(), any());
	}
}
