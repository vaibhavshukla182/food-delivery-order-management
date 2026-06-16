package com.vaibhav.fooddelivery.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.enums.PaymentMethod;
import com.vaibhav.fooddelivery.domain.enums.PaymentStatus;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.MenuItem;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.OrderItemRequest;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.PaymentRequest;
import com.vaibhav.fooddelivery.dto.customer.OrderPlacementDtos.PlaceOrderRequest;
import com.vaibhav.fooddelivery.event.OrderPlacedEvent;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.PaymentFailedException;
import com.vaibhav.fooddelivery.payment.MockPaymentGateway;
import com.vaibhav.fooddelivery.payment.MockPaymentGateway.PaymentResult;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;

@ExtendWith(MockitoExtension.class)
class OrderPlacementServiceTest {

	@Mock
	private CustomerAccessService customerAccessService;

	@Mock
	private MenuItemRepository menuItemRepository;

	@Mock
	private MockPaymentGateway paymentGateway;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private RestaurantRepository restaurantRepository;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	private OrderPlacementService orderPlacementService;
	private User customer;
	private Restaurant restaurant;
	private MenuItem dosa;

	@BeforeEach
	void setUp() {
		orderPlacementService = new OrderPlacementService(
				customerAccessService,
				menuItemRepository,
				paymentGateway,
				orderRepository,
				restaurantRepository,
				eventPublisher);

		customer = user(1L, "customer", Role.CUSTOMER);
		restaurant = restaurant(10L);
		dosa = menuItem(100L, restaurant, 5);
	}

	@Test
	void placeOrderDeductsStockCreatesPaymentAndPublishesEvent() {
		when(customerAccessService.getCurrentCustomer()).thenReturn(customer);
		when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
		when(menuItemRepository.findAllByIdInForUpdate(List.of(dosa.getId()))).thenReturn(List.of(dosa));
		when(paymentGateway.charge(PaymentMethod.MOCK_CARD, "4111111111111111", BigDecimal.valueOf(240)))
				.thenReturn(new PaymentResult(true, "mock-123", null));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			order.setId(55L);
			return order;
		});

		orderPlacementService.placeOrder(new PlaceOrderRequest(
				restaurant.getId(),
				List.of(new OrderItemRequest(dosa.getId(), 2)),
				new PaymentRequest(PaymentMethod.MOCK_CARD, "4111111111111111"),
				"221B Baker Street"));

		ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
		verify(orderRepository).save(orderCaptor.capture());
		Order savedOrder = orderCaptor.getValue();

		assertThat(dosa.getStockQuantity()).isEqualTo(3);
		assertThat(savedOrder.getItems()).hasSize(1);
		assertThat(savedOrder.getTotalAmount()).isEqualByComparingTo("240");
		assertThat(savedOrder.getPayment().getStatus()).isEqualTo(PaymentStatus.CAPTURED);
		verify(eventPublisher).publishEvent(any(OrderPlacedEvent.class));
	}

	@Test
	void insufficientStockPreventsOrderCreation() {
		when(customerAccessService.getCurrentCustomer()).thenReturn(customer);
		when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
		when(menuItemRepository.findAllByIdInForUpdate(List.of(dosa.getId()))).thenReturn(List.of(dosa));

		assertThatThrownBy(() -> orderPlacementService.placeOrder(new PlaceOrderRequest(
				restaurant.getId(),
				List.of(new OrderItemRequest(dosa.getId(), 6)),
				new PaymentRequest(PaymentMethod.MOCK_CARD, "4111111111111111"),
				"221B Baker Street")))
				.isInstanceOf(ConflictException.class)
				.extracting("code")
				.isEqualTo("INSUFFICIENT_STOCK");

		assertThat(dosa.getStockQuantity()).isEqualTo(5);
		verify(orderRepository, never()).save(any(Order.class));
		verify(eventPublisher, never()).publishEvent(any());
	}

	@Test
	void paymentFailureStopsOrderCreation() {
		when(customerAccessService.getCurrentCustomer()).thenReturn(customer);
		when(restaurantRepository.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));
		when(menuItemRepository.findAllByIdInForUpdate(List.of(dosa.getId()))).thenReturn(List.of(dosa));
		when(paymentGateway.charge(PaymentMethod.MOCK_CARD, "4000000000000000", BigDecimal.valueOf(120)))
				.thenReturn(new PaymentResult(false, null, "Mock card was declined"));

		assertThatThrownBy(() -> orderPlacementService.placeOrder(new PlaceOrderRequest(
				restaurant.getId(),
				List.of(new OrderItemRequest(dosa.getId(), 1)),
				new PaymentRequest(PaymentMethod.MOCK_CARD, "4000000000000000"),
				"221B Baker Street")))
				.isInstanceOf(PaymentFailedException.class);

		verify(orderRepository, never()).save(any(Order.class));
		verify(eventPublisher, never()).publishEvent(any());
	}

	private User user(Long id, String username, Role role) {
		User user = new User();
		user.setId(id);
		user.setUsername(username);
		user.setPasswordHash("hash");
		user.setRole(role);
		return user;
	}

	private Restaurant restaurant(Long id) {
		City city = new City();
		city.setId(5L);
		city.setName("Bengaluru");

		Restaurant restaurant = new Restaurant();
		restaurant.setId(id);
		restaurant.setName("Spice Route");
		restaurant.setCity(city);
		restaurant.setActive(true);
		return restaurant;
	}

	private MenuItem menuItem(Long id, Restaurant restaurant, int stockQuantity) {
		MenuItem item = new MenuItem();
		item.setId(id);
		item.setRestaurant(restaurant);
		item.setName("Masala Dosa");
		item.setPrice(BigDecimal.valueOf(120));
		item.setStockQuantity(stockQuantity);
		item.setAvailable(true);
		return item;
	}
}
