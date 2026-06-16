package com.vaibhav.fooddelivery.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.vaibhav.fooddelivery.repository.DeliveryAssignmentRepository;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.ReviewRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;
import com.vaibhav.fooddelivery.security.InMemoryUserConfig;

@SpringBootTest
@AutoConfigureMockMvc
class ReviewIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CityRepository cityRepository;

	@Autowired
	private DeliveryAssignmentRepository deliveryAssignmentRepository;

	@Autowired
	private DeliveryPartnerRepository deliveryPartnerRepository;

	@Autowired
	private MenuItemRepository menuItemRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private RestaurantRepository restaurantRepository;

	@Autowired
	private ReviewRepository reviewRepository;

	@Autowired
	private UserRepository userRepository;

	private Restaurant restaurant;
	private User customer;

	@BeforeEach
	void setUp() {
		reviewRepository.deleteAll();
		deliveryAssignmentRepository.deleteAll();
		orderRepository.deleteAll();
		menuItemRepository.deleteAll();
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();

		City city = cityRepository.save(city());
		User owner = userRepository.save(user("review-owner", Role.RESTAURANT_OWNER));
		customer = userRepository.save(user(InMemoryUserConfig.CUSTOMER_USERNAME, Role.CUSTOMER));
		restaurant = restaurantRepository.save(restaurant(city, owner));
	}

	@Test
	void customerCanReviewDeliveredOrderOnce() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.DELIVERED));

		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 5,
								  "comment": "Great food"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.orderId").value(order.getId()))
				.andExpect(jsonPath("$.rating").value(5));

		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 4,
								  "comment": "Second review"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("REVIEW_ALREADY_EXISTS"));
	}

	@Test
	void customerCannotReviewNonDeliveredOrder() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.OUT_FOR_DELIVERY));

		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 5,
								  "comment": "Too soon"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ORDER_NOT_DELIVERED"));
	}

	@Test
	void ratingMustBeBetweenOneAndFive() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.DELIVERED));

		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 6,
								  "comment": "Invalid"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.details.rating").exists());
	}

	@Test
	void nonCustomerCannotReviewOrder() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.DELIVERED));

		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.PARTNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 5,
								  "comment": "Nope"
								}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void authenticatedUsersCanListRestaurantReviews() throws Exception {
		Order order = orderRepository.save(order(OrderStatus.DELIVERED));
		mockMvc.perform(post("/api/v1/orders/{orderId}/review", order.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "rating": 5,
								  "comment": "Great food"
								}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/v1/restaurants/{restaurantId}/reviews", restaurant.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].rating").value(5))
				.andExpect(jsonPath("$[0].restaurantId").value(restaurant.getId()));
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

	private Restaurant restaurant(City city, User owner) {
		Restaurant restaurant = new Restaurant();
		restaurant.setName("Spice Route");
		restaurant.setAddress("MG Road");
		restaurant.setCity(city);
		restaurant.setOwner(owner);
		restaurant.setActive(true);
		return restaurant;
	}

	private Order order(OrderStatus status) {
		Order order = new Order();
		order.setCustomer(customer);
		order.setRestaurant(restaurant);
		order.setStatus(status);
		order.setTotalAmount(BigDecimal.valueOf(120));
		order.setDeliveryAddress("221B Baker Street");
		return order;
	}
}
