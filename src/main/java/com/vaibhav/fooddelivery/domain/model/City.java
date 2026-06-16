package com.vaibhav.fooddelivery.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
		name = "cities",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_cities_name_state_country",
				columnNames = { "name", "state", "country" }))
public class City extends BaseEntity {

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 100)
	private String state;

	@Column(nullable = false, length = 2)
	private String country = "IN";
}
