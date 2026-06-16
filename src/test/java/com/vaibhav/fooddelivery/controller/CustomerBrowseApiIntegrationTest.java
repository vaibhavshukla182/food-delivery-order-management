package com.vaibhav.fooddelivery.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.MenuItem;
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
class CustomerBrowseApiIntegrationTest {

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

	private City bengaluru;
	private City mumbai;
	private Restaurant activeRestaurant;

	@BeforeEach
	void setUp() {
		orderRepository.deleteAll();
		menuItemRepository.deleteAll();
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();

		bengaluru = cityRepository.save(city("Bengaluru", "Karnataka"));
		mumbai = cityRepository.save(city("Mumbai", "Maharashtra"));

		User owner = userRepository.save(user("browse-owner", Role.RESTAURANT_OWNER));
		User inactiveOwner = userRepository.save(user("browse-inactive-owner", Role.RESTAURANT_OWNER));

		activeRestaurant = restaurantRepository.save(restaurant("Spice Route", bengaluru, owner, true));
		restaurantRepository.save(restaurant("Closed Kitchen", bengaluru, inactiveOwner, false));

		menuItemRepository.save(menuItem(activeRestaurant, "Masala Dosa", true));
		menuItemRepository.save(menuItem(activeRestaurant, "Filter Coffee", false));
	}

	@Test
	void customerCanListCities() throws Exception {
		mockMvc.perform(get("/api/v1/cities")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.name == 'Bengaluru')]").exists())
				.andExpect(jsonPath("$[?(@.name == 'Mumbai')]").exists());
	}

	@Test
	void customerCanListActiveRestaurantsByCity() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants")
						.param("cityId", bengaluru.getId().toString())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Spice Route"))
				.andExpect(jsonPath("$[0].cityId").value(bengaluru.getId()))
				.andExpect(jsonPath("$[?(@.name == 'Closed Kitchen')]").doesNotExist());
	}

	@Test
	void customerCanListMenuItemsByRestaurant() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants/{restaurantId}/menu", activeRestaurant.getId())
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.name == 'Masala Dosa')]").exists())
				.andExpect(jsonPath("$[?(@.name == 'Filter Coffee')]").exists());
	}

	@Test
	void restaurantBrowseWithUnknownCityReturns404() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants")
						.param("cityId", "9999")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
	}

	@Test
	void browseApisRequireAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/restaurants")
						.param("cityId", mumbai.getId().toString()))
				.andExpect(status().isUnauthorized());
	}

	private City city(String name, String state) {
		City city = new City();
		city.setName(name);
		city.setState(state);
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

	private Restaurant restaurant(String name, City city, User owner, boolean active) {
		Restaurant restaurant = new Restaurant();
		restaurant.setName(name);
		restaurant.setAddress("MG Road");
		restaurant.setCity(city);
		restaurant.setOwner(owner);
		restaurant.setActive(active);
		return restaurant;
	}

	private MenuItem menuItem(Restaurant restaurant, String name, boolean available) {
		MenuItem menuItem = new MenuItem();
		menuItem.setRestaurant(restaurant);
		menuItem.setName(name);
		menuItem.setPrice(BigDecimal.valueOf(120));
		menuItem.setStockQuantity(10);
		menuItem.setAvailable(available);
		return menuItem;
	}
}
