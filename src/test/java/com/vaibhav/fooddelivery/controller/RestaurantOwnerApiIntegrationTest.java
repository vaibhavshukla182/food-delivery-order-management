package com.vaibhav.fooddelivery.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.repository.CityRepository;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;
import com.vaibhav.fooddelivery.security.InMemoryUserConfig;

@SpringBootTest
@AutoConfigureMockMvc
class RestaurantOwnerApiIntegrationTest {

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

	private City city;
	private User owner;
	private User customer;
	private Restaurant restaurant;

	@BeforeEach
	void setUp() {
		orderRepository.deleteAll();
		menuItemRepository.deleteAll();
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();

		city = cityRepository.save(city("Bengaluru"));
		owner = userRepository.save(user(InMemoryUserConfig.OWNER_USERNAME, Role.RESTAURANT_OWNER));
		customer = userRepository.save(user(InMemoryUserConfig.CUSTOMER_USERNAME, Role.CUSTOMER));
		restaurant = restaurantRepository.save(restaurant("Spice Route", owner));
	}

	@Test
	void ownerCanCreateAndUpdateOwnMenuItem() throws Exception {
		String location = mockMvc.perform(post("/api/v1/restaurants/{restaurantId}/menu", restaurant.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Masala Dosa",
								  "description": "Crispy rice crepe",
								  "price": 120.00,
								  "stockQuantity": 10,
								  "available": true
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Masala Dosa"))
				.andExpect(jsonPath("$.stockQuantity").value(10))
				.andReturn()
				.getResponse()
				.getHeader("Location");

		String menuItemId = location.substring(location.lastIndexOf('/') + 1);
		mockMvc.perform(put("/api/v1/restaurants/{restaurantId}/menu/{menuItemId}", restaurant.getId(), menuItemId)
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Plain Dosa",
								  "description": "Crispy rice crepe",
								  "price": 90.00,
								  "stockQuantity": 5,
								  "available": false
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Plain Dosa"))
				.andExpect(jsonPath("$.available").value(false));
	}

	@Test
	void customerCannotCreateMenuItem() throws Exception {
		mockMvc.perform(post("/api/v1/restaurants/{restaurantId}/menu", restaurant.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Masala Dosa",
								  "price": 120.00,
								  "stockQuantity": 10,
								  "available": true
								}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void ownerCannotManageAnotherOwnersMenu() throws Exception {
		User otherOwner = userRepository.save(user("other-owner", Role.RESTAURANT_OWNER));
		Restaurant otherRestaurant = restaurantRepository.save(restaurant("Other Kitchen", otherOwner));

		mockMvc.perform(post("/api/v1/restaurants/{restaurantId}/menu", otherRestaurant.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Idli",
								  "price": 80.00,
								  "stockQuantity": 10,
								  "available": true
								}
								"""))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	void ownerCanListAndAcceptPlacedRestaurantOrder() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.PLACED));

		mockMvc.perform(get("/api/v1/restaurants/{restaurantId}/orders", restaurant.getId())
						.param("status", "PLACED")
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(order.getId()));

		mockMvc.perform(post("/api/v1/orders/{orderId}/accept", order.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACCEPTED"));
	}

	@Test
	void rejectRequiresPlacedOrder() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.ACCEPTED));

		mockMvc.perform(post("/api/v1/orders/{orderId}/reject", order.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_ORDER_STATE"));
	}

	@Test
	void menuValidationRejectsNegativeStock() throws Exception {
		mockMvc.perform(post("/api/v1/restaurants/{restaurantId}/menu", restaurant.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Masala Dosa",
								  "price": 120.00,
								  "stockQuantity": -1,
								  "available": true
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.details.stockQuantity").exists());
	}

	private City city(String name) {
		City newCity = new City();
		newCity.setName(name);
		newCity.setState("Karnataka");
		newCity.setCountry("IN");
		return newCity;
	}

	private User user(String username, Role role) {
		User newUser = new User();
		newUser.setUsername(username);
		newUser.setPasswordHash("hash");
		newUser.setDisplayName(username);
		newUser.setRole(role);
		return newUser;
	}

	private Restaurant restaurant(String name, User ownerUser) {
		Restaurant newRestaurant = new Restaurant();
		newRestaurant.setName(name);
		newRestaurant.setAddress("MG Road");
		newRestaurant.setCity(city);
		newRestaurant.setOwner(ownerUser);
		newRestaurant.setActive(true);
		return newRestaurant;
	}

	private Order order(OrderStatus status) {
		Order newOrder = new Order();
		newOrder.setCustomer(customer);
		newOrder.setRestaurant(restaurant);
		newOrder.setStatus(status);
		newOrder.setTotalAmount(BigDecimal.valueOf(120));
		newOrder.setDeliveryAddress("221B Baker Street");
		return newOrder;
	}
}
