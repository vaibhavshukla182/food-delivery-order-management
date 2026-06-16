package com.vaibhav.fooddelivery.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {

	List<DeliveryAssignment> findByStatus(DeliveryAssignmentStatus status);

	Optional<DeliveryAssignment> findByOrderId(Long orderId);

	@Query("""
			select assignment
			from DeliveryAssignment assignment
			join assignment.order order
			join order.restaurant restaurant
			where assignment.status = :status
			  and restaurant.city.id = :cityId
			order by assignment.createdAt
			""")
	List<DeliveryAssignment> findAvailableByCity(
			@Param("cityId") Long cityId,
			@Param("status") DeliveryAssignmentStatus status);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update DeliveryAssignment assignment
			set assignment.partner = :partner,
			    assignment.status = :claimedStatus,
			    assignment.claimedAt = :claimedAt
			where assignment.id = :assignmentId
			  and assignment.status = :openStatus
			""")
	int claimOpenAssignment(
			@Param("assignmentId") Long assignmentId,
			@Param("partner") DeliveryPartner partner,
			@Param("openStatus") DeliveryAssignmentStatus openStatus,
			@Param("claimedStatus") DeliveryAssignmentStatus claimedStatus,
			@Param("claimedAt") Instant claimedAt);
}
