package com.vaibhav.fooddelivery.service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.enums.PaymentStatus;
import com.vaibhav.fooddelivery.domain.model.MenuItem;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.OrderItem;
import com.vaibhav.fooddelivery.domain.model.Payment;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.OrderItemRequest;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.OrderResponse;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.PlaceOrderRequest;
import com.vaibhav.fooddelivery.event.OrderPlacedEvent;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.PaymentFailedException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.payment.MockPaymentGateway;
import com.vaibhav.fooddelivery.payment.MockPaymentGateway.PaymentResult;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;

@Service
public class OrderPlacementService {

	private final CustomerAccessService customerAccessService;
	private final MenuItemRepository menuItemRepository;
	private final MockPaymentGateway paymentGateway;
	private final OrderRepository orderRepository;
	private final RestaurantRepository restaurantRepository;
	private final ApplicationEventPublisher eventPublisher;

	public OrderPlacementService(
			CustomerAccessService customerAccessService,
			MenuItemRepository menuItemRepository,
			MockPaymentGateway paymentGateway,
			OrderRepository orderRepository,
			RestaurantRepository restaurantRepository,
			ApplicationEventPublisher eventPublisher) {
		this.customerAccessService = customerAccessService;
		this.menuItemRepository = menuItemRepository;
		this.paymentGateway = paymentGateway;
		this.orderRepository = orderRepository;
		this.restaurantRepository = restaurantRepository;
		this.eventPublisher = eventPublisher;
	}

	@Transactional
	public OrderResponse placeOrder(PlaceOrderRequest request) {
		User customer = customerAccessService.getCurrentCustomer();
		Restaurant restaurant = restaurantRepository.findById(request.restaurantId())
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", request.restaurantId()));
		if (!restaurant.isActive()) {
			throw new ConflictException("RESTAURANT_UNAVAILABLE", "Restaurant is not accepting orders");
		}

		Map<Long, Integer> requestedQuantities = aggregateQuantities(request.items());
		List<MenuItem> lockedItems = lockMenuItems(requestedQuantities.keySet());
		validateItems(restaurant.getId(), requestedQuantities, lockedItems);

		Order order = new Order();
		order.setCustomer(customer);
		order.setRestaurant(restaurant);
		order.setStatus(OrderStatus.PLACED);
		order.setDeliveryAddress(request.deliveryAddress());

		BigDecimal totalAmount = BigDecimal.ZERO;
		for (MenuItem item : lockedItems) {
			int quantity = requestedQuantities.get(item.getId());
			item.setStockQuantity(item.getStockQuantity() - quantity);

			OrderItem orderItem = new OrderItem();
			orderItem.setOrder(order);
			orderItem.setMenuItem(item);
			orderItem.setMenuItemName(item.getName());
			orderItem.setUnitPrice(item.getPrice());
			orderItem.setQuantity(quantity);
			orderItem.setLineTotal(item.getPrice().multiply(BigDecimal.valueOf(quantity)));
			order.getItems().add(orderItem);
			totalAmount = totalAmount.add(orderItem.getLineTotal());
		}

		order.setTotalAmount(totalAmount);

		Payment payment = new Payment();
		payment.setOrder(order);
		payment.setAmount(totalAmount);
		payment.setMethod(request.payment().method());
		payment.setStatus(PaymentStatus.PENDING);
		order.setPayment(payment);

		PaymentResult paymentResult = paymentGateway.charge(
				request.payment().method(),
				request.payment().mockCardNumber(),
				totalAmount);
		if (!paymentResult.captured()) {
			payment.setStatus(PaymentStatus.FAILED);
			payment.setFailureReason(paymentResult.failureReason());
			throw new PaymentFailedException(paymentResult.failureReason());
		}

		payment.setStatus(PaymentStatus.CAPTURED);
		payment.setGatewayReference(paymentResult.gatewayReference());

		Order savedOrder = orderRepository.save(order);
		eventPublisher.publishEvent(new OrderPlacedEvent(
				savedOrder.getId(),
				customer.getId(),
				restaurant.getId(),
				savedOrder.getTotalAmount()));

		return OrderResponse.from(savedOrder);
	}

	private Map<Long, Integer> aggregateQuantities(List<OrderItemRequest> items) {
		Map<Long, Integer> quantities = new LinkedHashMap<>();
		for (OrderItemRequest item : items) {
			quantities.merge(item.menuItemId(), item.quantity(), Integer::sum);
		}
		return quantities;
	}

	private List<MenuItem> lockMenuItems(Collection<Long> menuItemIds) {
		List<Long> sortedIds = menuItemIds.stream().sorted().toList();
		List<MenuItem> lockedItems = menuItemRepository.findAllByIdInForUpdate(sortedIds);
		if (lockedItems.size() != sortedIds.size()) {
			throw new ResourceNotFoundException("Menu item", findMissingId(sortedIds, lockedItems));
		}
		return lockedItems;
	}

	private Long findMissingId(List<Long> requestedIds, List<MenuItem> foundItems) {
		Map<Long, MenuItem> foundById = foundItems.stream()
				.collect(Collectors.toMap(MenuItem::getId, Function.identity()));
		return requestedIds.stream()
				.filter(id -> !foundById.containsKey(id))
				.findFirst()
				.orElse(requestedIds.get(0));
	}

	private void validateItems(Long restaurantId, Map<Long, Integer> requestedQuantities, List<MenuItem> items) {
		for (MenuItem item : items) {
			if (!item.getRestaurant().getId().equals(restaurantId)) {
				throw new ConflictException(
						"MENU_ITEM_RESTAURANT_MISMATCH",
						"All menu items must belong to restaurant " + restaurantId);
			}
			if (!item.isAvailable()) {
				throw new ConflictException("MENU_ITEM_UNAVAILABLE", "Menu item " + item.getId() + " is unavailable");
			}
			int requested = requestedQuantities.get(item.getId());
			if (item.getStockQuantity() < requested) {
				throw new ConflictException(
						"INSUFFICIENT_STOCK",
						"Menu item " + item.getId() + " has insufficient stock");
			}
		}
	}
}
