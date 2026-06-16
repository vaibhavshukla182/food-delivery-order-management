package com.vaibhav.fooddelivery.service;

import java.util.Map;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.event.OrderStatusChangedEvent;
import com.vaibhav.fooddelivery.exception.ConflictException;

@Service
public class OrderLifecycleService {

	private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
			OrderStatus.PLACED, Set.of(OrderStatus.ACCEPTED, OrderStatus.REJECTED, OrderStatus.CANCELLED),
			OrderStatus.ACCEPTED, Set.of(OrderStatus.PREPARING),
			OrderStatus.PREPARING, Set.of(OrderStatus.OUT_FOR_DELIVERY),
			OrderStatus.OUT_FOR_DELIVERY, Set.of(OrderStatus.DELIVERED));

	private final ApplicationEventPublisher eventPublisher;

	public OrderLifecycleService(ApplicationEventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

	public void transition(Order order, OrderStatus targetStatus) {
		OrderStatus previousStatus = order.getStatus();
		if (previousStatus == targetStatus) {
			return;
		}

		if (!ALLOWED_TRANSITIONS.getOrDefault(previousStatus, Set.of()).contains(targetStatus)) {
			throw new ConflictException(
					"INVALID_ORDER_STATE",
					"Order " + order.getId() + " cannot transition from "
							+ previousStatus + " to " + targetStatus);
		}

		order.setStatus(targetStatus);
		eventPublisher.publishEvent(new OrderStatusChangedEvent(
				order.getId(),
				order.getCustomer().getId(),
				order.getRestaurant().getId(),
				previousStatus,
				targetStatus));
	}
}
