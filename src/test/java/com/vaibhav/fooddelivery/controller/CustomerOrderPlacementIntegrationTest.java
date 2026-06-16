package com.vaibhav.fooddelivery.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.MenuItem;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.event.OrderNotificationListener;
import com.vaibhav.fooddelivery.event.OrderPlacedEvent;
import com.vaibhav.fooddelivery.repository.CityRepository;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;
import com.vaibhav.fooddelivery.security.InMemoryUserConfig;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerOrderPlacementIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CityRepository cityRepository;

	@Autowired
	private DeliveryPartnerRepository deliveryPartnerRepository;

	@Autowired
	private MenuItemRepository menuItemRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private RestaurantRepository restaurantRepository;

	@Autowired
	private UserRepository userRepository;

	@SpyBean
	private OrderNotificationListener orderNotificationListener;

	private Restaurant restaurant;
	private Restaurant otherRestaurant;
	private MenuItem dosa;
	private MenuItem coffee;
	private MenuItem otherRestaurantItem;

	@BeforeEach
	void setUp() {
		orderRepository.deleteAll();
		menuItemRepository.deleteAll();
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();

		City city = cityRepository.save(city());
		User owner = userRepository.save(user("order-owner", Role.RESTAURANT_OWNER));
		User otherOwner = userRepository.save(user("other-order-owner", Role.RESTAURANT_OWNER));
		userRepository.save(user(InMemoryUserConfig.CUSTOMER_USERNAME, Role.CUSTOMER));

		restaurant = restaurantRepository.save(restaurant("Spice Route", city, owner));
		otherRestaurant = restaurantRepository.save(restaurant("Other Kitchen", city, otherOwner));

		dosa = menuItemRepository.save(menuItem(restaurant, "Masala Dosa", 5, true));
		coffee = menuItemRepository.save(menuItem(restaurant, "Filter Coffee", 3, true));
		otherRestaurantItem = menuItemRepository.save(menuItem(otherRestaurant, "Pizza", 5, true));
	}

	@Test
	void customerCanPlaceOrderAndStockIsDeducted() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "restaurantId": %d,
								  "items": [
								    { "menuItemId": %d, "quantity": 2 },
								    { "menuItemId": %d, "quantity": 1 }
								  ],
								  "payment": {
								    "method": "MOCK_CARD",
								    "mockCardNumber": "4111111111111111"
								  },
								  "deliveryAddress": "221B Baker Street"
								}
								""".formatted(restaurant.getId(), dosa.getId(), coffee.getId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PLACED"))
				.andExpect(jsonPath("$.paymentStatus").value("CAPTURED"))
				.andExpect(jsonPath("$.items.length()").value(2));

		org.assertj.core.api.Assertions.assertThat(menuItemRepository.findById(dosa.getId()).orElseThrow().getStockQuantity())
				.isEqualTo(3);
		org.assertj.core.api.Assertions.assertThat(menuItemRepository.findById(coffee.getId()).orElseThrow().getStockQuantity())
				.isEqualTo(2);
		org.assertj.core.api.Assertions.assertThat(orderRepository.count()).isEqualTo(1);
		verify(orderNotificationListener, timeout(1000)).onOrderPlaced(any(OrderPlacedEvent.class));
	}

	@Test
	void insufficientStockPreventsOversell() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "restaurantId": %d,
								  "items": [
								    { "menuItemId": %d, "quantity": 6 }
								  ],
								  "payment": {
								    "method": "MOCK_CARD",
								    "mockCardNumber": "4111111111111111"
								  },
								  "deliveryAddress": "221B Baker Street"
								}
								""".formatted(restaurant.getId(), dosa.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

		org.assertj.core.api.Assertions.assertThat(menuItemRepository.findById(dosa.getId()).orElseThrow().getStockQuantity())
				.isEqualTo(5);
		org.assertj.core.api.Assertions.assertThat(orderRepository.count()).isZero();
		verifyNoInteractions(orderNotificationListener);
	}

	@Test
	void paymentFailureRollsBackStockAndOrderCreation() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "restaurantId": %d,
								  "items": [
								    { "menuItemId": %d, "quantity": 2 }
								  ],
								  "payment": {
								    "method": "MOCK_CARD",
								    "mockCardNumber": "4000000000000000"
								  },
								  "deliveryAddress": "221B Baker Street"
								}
								""".formatted(restaurant.getId(), dosa.getId())))
				.andExpect(status().isPaymentRequired())
				.andExpect(jsonPath("$.code").value("PAYMENT_FAILED"));

		org.assertj.core.api.Assertions.assertThat(menuItemRepository.findById(dosa.getId()).orElseThrow().getStockQuantity())
				.isEqualTo(5);
		org.assertj.core.api.Assertions.assertThat(orderRepository.count()).isZero();
		verifyNoInteractions(orderNotificationListener);
	}

	@Test
	void mixedRestaurantOrderIsRejected() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "restaurantId": %d,
								  "items": [
								    { "menuItemId": %d, "quantity": 1 },
								    { "menuItemId": %d, "quantity": 1 }
								  ],
								  "payment": {
								    "method": "MOCK_CARD",
								    "mockCardNumber": "4111111111111111"
								  },
								  "deliveryAddress": "221B Baker Street"
								}
								""".formatted(restaurant.getId(), dosa.getId(), otherRestaurantItem.getId())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("MENU_ITEM_RESTAURANT_MISMATCH"));

		org.assertj.core.api.Assertions.assertThat(orderRepository.count()).isZero();
	}

	private City city() {
		City city = new City();
		city.setName("Bengaluru");
		city.setState("Karnataka");
		city.setCountry("IN");
		return city;
	}

	private User user(String username, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash("hash");
		user.setDisplayName(username);
		user.setRole(role);
		return user;
	}

	private Restaurant restaurant(String name, City city, User owner) {
		Restaurant restaurant = new Restaurant();
		restaurant.setName(name);
		restaurant.setAddress("MG Road");
		restaurant.setCity(city);
		restaurant.setOwner(owner);
		restaurant.setActive(true);
		return restaurant;
	}

	private MenuItem menuItem(Restaurant restaurant, String name, int stockQuantity, boolean available) {
		MenuItem menuItem = new MenuItem();
		menuItem.setRestaurant(restaurant);
		menuItem.setName(name);
		menuItem.setPrice(BigDecimal.valueOf(120));
		menuItem.setStockQuantity(stockQuantity);
		menuItem.setAvailable(available);
		return menuItem;
	}
}
