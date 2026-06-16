package com.vaibhav.fooddelivery.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
		name = "restaurants",
		indexes = @Index(name = "idx_restaurants_city_id", columnList = "city_id"))
public class Restaurant extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false, foreignKey = @ForeignKey(name = "fk_restaurants_city"))
	private City city;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(
			name = "owner_user_id",
			nullable = false,
			unique = true,
			foreignKey = @ForeignKey(name = "fk_restaurants_owner_user"))
	private User owner;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 255)
	private String address;

	@Column(nullable = false)
	private boolean active = true;
}
