package com.vaibhav.fooddelivery.domain.model;

import java.time.Instant;

import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
		name = "delivery_assignments",
		indexes = @Index(name = "idx_delivery_assignments_status", columnList = "status"))
public class DeliveryAssignment extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(
			name = "order_id",
			nullable = false,
			unique = true,
			foreignKey = @ForeignKey(name = "fk_delivery_assignments_order"))
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "partner_id", foreignKey = @ForeignKey(name = "fk_delivery_assignments_partner"))
	private DeliveryPartner partner;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private DeliveryAssignmentStatus status;

	@Version
	@Column(nullable = false)
	private long version;

	@Column(name = "claimed_at")
	private Instant claimedAt;
}
