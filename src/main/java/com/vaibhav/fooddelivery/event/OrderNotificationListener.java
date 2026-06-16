package com.vaibhav.fooddelivery.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderNotificationListener {

	private static final Logger log = LoggerFactory.getLogger(OrderNotificationListener.class);

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onOrderPlaced(OrderPlacedEvent event) {
		log.info(
				"Queued order placed notifications for order={}, customer={}, restaurant={}",
				event.orderId(),
				event.customerUserId(),
				event.restaurantId());
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onOrderStatusChanged(OrderStatusChangedEvent event) {
		log.info(
				"Queued order status notifications for order={}, status={} -> {}",
				event.orderId(),
				event.previousStatus(),
				event.newStatus());
	}
}
