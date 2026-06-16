package com.vaibhav.fooddelivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.event.OrderStatusChangedEvent;
import com.vaibhav.fooddelivery.exception.ConflictException;

@ExtendWith(MockitoExtension.class)
class OrderLifecycleServiceTest {

	@Mock
	private ApplicationEventPublisher eventPublisher;

	private OrderLifecycleService orderLifecycleService;

	@BeforeEach
	void setUp() {
		orderLifecycleService = new OrderLifecycleService(eventPublisher);
	}

	@Test
	void allowsValidLifecycleTransitionAndPublishesEvent() {
		Order order = order(OrderStatus.PLACED);

		orderLifecycleService.transition(order, OrderStatus.ACCEPTED);

		assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
		verify(eventPublisher).publishEvent(any(OrderStatusChangedEvent.class));
	}

	@Test
	void rejectsInvalidLifecycleTransition() {
		Order order = order(OrderStatus.PLACED);

		assertThatThrownBy(() -> orderLifecycleService.transition(order, OrderStatus.DELIVERED))
				.isInstanceOf(ConflictException.class)
				.extracting("code")
				.isEqualTo("INVALID_ORDER_STATE");

		assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
		verify(eventPublisher, never()).publishEvent(any());
	}

	@Test
	void sameStatusTransitionIsNoOp() {
		Order order = order(OrderStatus.ACCEPTED);

		orderLifecycleService.transition(order, OrderStatus.ACCEPTED);

		assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
		verify(eventPublisher, never()).publishEvent(any());
	}

	private Order order(OrderStatus status) {
		User customer = new User();
		customer.setId(1L);

		Restaurant restaurant = new Restaurant();
		restaurant.setId(2L);

		Order order = new Order();
		order.setId(3L);
		order.setCustomer(customer);
		order.setRestaurant(restaurant);
		order.setStatus(status);
		return order;
	}
}
