package com.vaibhav.fooddelivery.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.enums.OrderStatus;
import com.vaibhav.fooddelivery.domain.enums.VehicleType;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.domain.model.Order;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.event.OrderNotificationListener;
import com.vaibhav.fooddelivery.event.OrderStatusChangedEvent;
import com.vaibhav.fooddelivery.repository.CityRepository;
import com.vaibhav.fooddelivery.repository.DeliveryAssignmentRepository;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;
import com.vaibhav.fooddelivery.repository.OrderRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;
import com.vaibhav.fooddelivery.security.InMemoryUserConfig;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryAssignmentIntegrationTest {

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
	private UserRepository userRepository;

	@SpyBean
	private OrderNotificationListener orderNotificationListener;

	private City city;
	private Restaurant restaurant;
	private Order acceptedOrder;

	@BeforeEach
	void setUp() {
		cleanDatabase();

		city = cityRepository.save(city());
		User owner = userRepository.save(user(InMemoryUserConfig.OWNER_USERNAME, Role.RESTAURANT_OWNER));
		User customer = userRepository.save(user(InMemoryUserConfig.CUSTOMER_USERNAME, Role.CUSTOMER));
		User partner = userRepository.save(user(InMemoryUserConfig.PARTNER_USERNAME, Role.DELIVERY_PARTNER));
		User partnerTwo = userRepository.save(user(InMemoryUserConfig.PARTNER_TWO_USERNAME, Role.DELIVERY_PARTNER));

		restaurant = restaurantRepository.save(restaurant(owner));
		deliveryPartnerRepository.save(deliveryPartner(partner));
		deliveryPartnerRepository.save(deliveryPartner(partnerTwo));
		acceptedOrder = orderRepository.save(order(customer, OrderStatus.ACCEPTED));
	}

	@AfterEach
	void tearDown() {
		cleanDatabase();
	}

	@Test
	void preparingOrderCreatesAssignmentThatOnlyOnePartnerCanClaim() throws Exception {
		mockMvc.perform(post("/api/v1/orders/{orderId}/preparing", acceptedOrder.getId())
						.with(httpBasic(InMemoryUserConfig.OWNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PREPARING"));
		verifyStatusNotification(OrderStatus.PREPARING);

		String assignmentId = mockMvc.perform(get("/api/v1/delivery/available")
						.with(httpBasic(InMemoryUserConfig.PARTNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].orderId").value(acceptedOrder.getId()))
				.andExpect(jsonPath("$[0].assignmentStatus").value("OPEN"))
				.andReturn()
				.getResponse()
				.getContentAsString()
				.replaceAll(".*\"id\":(\\d+).*", "$1");

		mockMvc.perform(post("/api/v1/delivery/assignments/{assignmentId}/claim", assignmentId)
						.with(httpBasic(InMemoryUserConfig.PARTNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.assignmentStatus").value("CLAIMED"))
				.andExpect(jsonPath("$.orderStatus").value("OUT_FOR_DELIVERY"));
		verifyStatusNotification(OrderStatus.OUT_FOR_DELIVERY);

		mockMvc.perform(post("/api/v1/delivery/assignments/{assignmentId}/claim", assignmentId)
						.with(httpBasic(InMemoryUserConfig.PARTNER_TWO_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("ASSIGNMENT_ALREADY_TAKEN"));

		mockMvc.perform(post("/api/v1/orders/{orderId}/delivered", acceptedOrder.getId())
						.with(httpBasic(InMemoryUserConfig.PARTNER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.orderStatus").value("DELIVERED"));
		verifyStatusNotification(OrderStatus.DELIVERED);
	}

	@Test
	void deliveryAvailableRequiresPartnerProfile() throws Exception {
		mockMvc.perform(get("/api/v1/delivery/available")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isForbidden());
	}

	private void cleanDatabase() {
		deliveryAssignmentRepository.deleteAll();
		orderRepository.deleteAll();
		menuItemRepository.deleteAll();
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();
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

	private DeliveryPartner deliveryPartner(User user) {
		DeliveryPartner partner = new DeliveryPartner();
		partner.setUser(user);
		partner.setCity(city);
		partner.setVehicleType(VehicleType.BIKE);
		partner.setActive(true);
		return partner;
	}

	private Order order(User customer, OrderStatus status) {
		Order order = new Order();
		order.setCustomer(customer);
		order.setRestaurant(restaurant);
		order.setStatus(status);
		order.setTotalAmount(BigDecimal.valueOf(120));
		order.setDeliveryAddress("221B Baker Street");
		return order;
	}

	private void verifyStatusNotification(OrderStatus status) {
		verify(orderNotificationListener, timeout(1000)).onOrderStatusChanged(argThat(
				(OrderStatusChangedEvent event) -> event.orderId().equals(acceptedOrder.getId())
						&& event.newStatus() == status));
	}
}
