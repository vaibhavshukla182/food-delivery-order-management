package com.vaibhav.fooddelivery.domain.model;

import com.vaibhav.fooddelivery.domain.enums.VehicleType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "delivery_partners")
public class DeliveryPartner extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_delivery_partners_user"))
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false, foreignKey = @ForeignKey(name = "fk_delivery_partners_city"))
	private City city;

	@Enumerated(EnumType.STRING)
	@Column(name = "vehicle_type", length = 30)
	private VehicleType vehicleType;

	@Column(nullable = false)
	private boolean active = true;
}
