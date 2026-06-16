package com.vaibhav.fooddelivery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {

	List<DeliveryAssignment> findByStatus(DeliveryAssignmentStatus status);

	Optional<DeliveryAssignment> findByOrderId(Long orderId);
}
