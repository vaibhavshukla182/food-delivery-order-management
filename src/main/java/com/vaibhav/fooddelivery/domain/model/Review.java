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
		name = "reviews",
		indexes = @Index(name = "idx_reviews_restaurant_id", columnList = "restaurant_id"))
public class Review extends BaseEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_reviews_order"))
	private Order order;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reviews_customer_user"))
	private User customer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "restaurant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reviews_restaurant"))
	private Restaurant restaurant;

	@Column(nullable = false)
	private short rating;

	@Column(columnDefinition = "TEXT")
	private String comment;
}
