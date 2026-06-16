package com.vaibhav.fooddelivery.domain.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
		name = "orders",
		indexes = {
				@Index(name = "idx_orders_restaurant_status", columnList = "restaurant_id,status"),
				@Index(name = "idx_orders_customer_user_id", columnList = "customer_user_id"),
				@Index(name = "idx_orders_idempotency_key", columnList = "idempotency_key")
		})
public class Order extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_customer_user"))
	private User customer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "restaurant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_restaurant"))
	private Restaurant restaurant;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private OrderStatus status;

	@Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal totalAmount;

	@Column(name = "delivery_address", nullable = false)
	private String deliveryAddress;

	@Column(name = "idempotency_key", unique = true, length = 64)
	private String idempotencyKey;

	@Version
	@Column(nullable = false)
	private long version;

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<OrderItem> items = new ArrayList<>();

	@OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private Payment payment;

	@OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private DeliveryAssignment deliveryAssignment;

	@OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private Review review;
}
