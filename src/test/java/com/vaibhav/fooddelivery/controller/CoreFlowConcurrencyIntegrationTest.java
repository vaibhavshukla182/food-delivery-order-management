package com.vaibhav.fooddelivery.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.enums.DeliveryAssignmentStatus;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.enums.VehicleType;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.DeliveryAssignment;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.domain.model.MenuItem;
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
class CoreFlowConcurrencyIntegrationTest {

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

	private City city;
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

		city = cityRepository.save(city());
		User owner = userRepository.save(user("concurrent-owner", Role.RESTAURANT_OWNER));
		customer = userRepository.save(user(InMemoryUserConfig.CUSTOMER_USERNAME, Role.CUSTOMER));
		restaurant = restaurantRepository.save(restaurant(owner));
	}

	@Test
	void successfulOrderPlacementPersistsOrderAndDeductsStock() throws Exception {
		MenuItem item = menuItemRepository.save(menuItem("Masala Dosa", 2));

		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content(orderPayload(item.getId(), 1)))
				.andExpect(status().isCreated());

		assertThat(orderRepository.count()).isEqualTo(1);
		assertThat(menuItemRepository.findById(item.getId()).orElseThrow().getStockQuantity()).isEqualTo(1);
	}

	@Test
	void concurrentOrdersShouldNotOversellStock() throws Exception {
		MenuItem item = menuItemRepository.save(menuItem("Last Dosa", 1));
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			List<Future<Integer>> results = new ArrayList<>();
			for (int i = 0; i < 2; i++) {
				results.add(executor.submit(() -> {
					start.await();
					return mockMvc.perform(post("/api/v1/orders")
									.with(httpBasic(
											InMemoryUserConfig.CUSTOMER_USERNAME,
											InMemoryUserConfig.DEFAULT_PASSWORD))
									.contentType(MediaType.APPLICATION_JSON)
									.content(orderPayload(item.getId(), 1)))
							.andReturn()
							.getResponse()
							.getStatus();
				}));
			}

			start.countDown();

			List<Integer> statuses = results.stream()
					.map(this::get)
					.toList();

			assertThat(statuses).containsExactlyInAnyOrder(201, 409);
			assertThat(menuItemRepository.findById(item.getId()).orElseThrow().getStockQuantity()).isZero();
			assertThat(orderRepository.count()).isEqualTo(1);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void multipleDeliveryPartnersAcceptingSameOrderAllowsOnlyOneSuccess() throws Exception {
		User partnerOneUser = userRepository.save(user(InMemoryUserConfig.PARTNER_USERNAME, Role.DELIVERY_PARTNER));
		User partnerTwoUser = userRepository.save(user(InMemoryUserConfig.PARTNER_TWO_USERNAME, Role.DELIVERY_PARTNER));
		deliveryPartnerRepository.save(deliveryPartner(partnerOneUser));
		deliveryPartnerRepository.save(deliveryPartner(partnerTwoUser));

		Order order = orderRepository.save(order(OrderStatus.PREPARING));
		DeliveryAssignment assignment = new DeliveryAssignment();
		assignment.setOrder(order);
		assignment.setStatus(DeliveryAssignmentStatus.OPEN);
		DeliveryAssignment savedAssignment = deliveryAssignmentRepository.save(assignment);

		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Integer> firstResult = submitClaim(executor, start, savedAssignment.getId(), InMemoryUserConfig.PARTNER_USERNAME);
			Future<Integer> secondResult = submitClaim(executor, start, savedAssignment.getId(), InMemoryUserConfig.PARTNER_TWO_USERNAME);

			start.countDown();

			assertThat(List.of(get(firstResult), get(secondResult))).containsExactlyInAnyOrder(200, 409);
			DeliveryAssignment claimedAssignment = deliveryAssignmentRepository.findById(savedAssignment.getId()).orElseThrow();
			assertThat(claimedAssignment.getStatus()).isEqualTo(DeliveryAssignmentStatus.CLAIMED);
			assertThat(claimedAssignment.getPartner()).isNotNull();
			assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
					.isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void unauthorizedRoleIsRejected() throws Exception {
		MenuItem item = menuItemRepository.save(menuItem("Masala Dosa", 1));

		mockMvc.perform(post("/api/v1/orders")
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content(orderPayload(item.getId(), 1)))
				.andExpect(status().isForbidden());
	}

	private Future<Integer> submitClaim(
			ExecutorService executor,
			CountDownLatch start,
			Long assignmentId,
			String username) {
		return executor.submit(() -> {
			start.await();
			return mockMvc.perform(post("/api/v1/delivery/assignments/{assignmentId}/claim", assignmentId)
							.with(httpBasic(username, InMemoryUserConfig.DEFAULT_PASSWORD)))
					.andReturn()
					.getResponse()
					.getStatus();
		});
	}

	private Integer get(Future<Integer> future) {
		try {
			return future.get();
		} catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	private String orderPayload(Long itemId, int quantity) {
		return """
				{
				  "restaurantId": %d,
				  "items": [
				    { "menuItemId": %d, "quantity": %d }
				  ],
				  "payment": {
				    "method": "MOCK_CARD",
				    "mockCardNumber": "4111111111111111"
				  },
				  "deliveryAddress": "221B Baker Street"
				}
				""".formatted(restaurant.getId(), itemId, quantity);
	}

	private City city() {
		City newCity = new City();
		newCity.setName("Bengaluru");
		newCity.setState("Karnataka");
		newCity.setCountry("IN");
		return newCity;
	}

	private User user(String username, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash("hash");
		user.setDisplayName(username);
		user.setRole(role);
		return user;
	}

	private Restaurant restaurant(User owner) {
		Restaurant newRestaurant = new Restaurant();
		newRestaurant.setName("Spice Route");
		newRestaurant.setAddress("MG Road");
		newRestaurant.setCity(city);
		newRestaurant.setOwner(owner);
		newRestaurant.setActive(true);
		return newRestaurant;
	}

	private MenuItem menuItem(String name, int stockQuantity) {
		MenuItem item = new MenuItem();
		item.setRestaurant(restaurant);
		item.setName(name);
		item.setPrice(BigDecimal.valueOf(120));
		item.setStockQuantity(stockQuantity);
		item.setAvailable(true);
		return item;
	}

	private DeliveryPartner deliveryPartner(User user) {
		DeliveryPartner partner = new DeliveryPartner();
		partner.setUser(user);
		partner.setCity(city);
		partner.setVehicleType(VehicleType.BIKE);
		partner.setActive(true);
		return partner;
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
