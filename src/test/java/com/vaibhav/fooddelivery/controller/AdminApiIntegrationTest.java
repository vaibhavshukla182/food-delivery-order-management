package com.vaibhav.fooddelivery.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.repository.CityRepository;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;
import com.vaibhav.fooddelivery.security.InMemoryUserConfig;

@SpringBootTest
@AutoConfigureMockMvc
class AdminApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CityRepository cityRepository;

	@Autowired
	private DeliveryPartnerRepository deliveryPartnerRepository;

	@Autowired
	private RestaurantRepository restaurantRepository;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void setUp() {
		deliveryPartnerRepository.deleteAll();
		restaurantRepository.deleteAll();
		cityRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void cityCrud_withAdminRole_succeeds() throws Exception {
		String location = mockMvc.perform(post("/api/v1/cities")
						.with(httpBasic(InMemoryUserConfig.ADMIN_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Mumbai",
								  "state": "Maharashtra",
								  "country": "IN"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Mumbai"))
				.andReturn()
				.getResponse()
				.getHeader("Location");

		mockMvc.perform(get(location)
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.state").value("Maharashtra"));
	}

	@Test
	void createCity_withInvalidRequest_returnsValidationError() throws Exception {
		mockMvc.perform(post("/api/v1/cities")
						.with(httpBasic(InMemoryUserConfig.ADMIN_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.details.name").exists());
	}

	@Test
	void createRestaurant_requiresRestaurantOwnerUser() throws Exception {
		Long cityId = createCity();
		Long customerId = createUser("restaurant-customer", Role.CUSTOMER);

		mockMvc.perform(post("/api/v1/restaurants")
						.with(httpBasic(InMemoryUserConfig.ADMIN_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "cityId": %d,
								  "ownerUserId": %d,
								  "name": "Wrong Owner Role",
								  "address": "MG Road"
								}
								""".formatted(cityId, customerId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_USER_ROLE"));
	}

	@Test
	void adminCanCreateRestaurantAndDeliveryPartner() throws Exception {
		Long cityId = createCity();
		Long ownerId = createUser("restaurant-owner", Role.RESTAURANT_OWNER);
		Long partnerUserId = createUser("delivery-user", Role.DELIVERY_PARTNER);

		mockMvc.perform(post("/api/v1/restaurants")
						.with(httpBasic(InMemoryUserConfig.ADMIN_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "cityId": %d,
								  "ownerUserId": %d,
								  "name": "Spice Route",
								  "address": "MG Road"
								}
								""".formatted(cityId, ownerId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ownerUserId").value(ownerId))
				.andExpect(jsonPath("$.active").value(true));

		mockMvc.perform(post("/api/v1/delivery-partners")
						.with(httpBasic(InMemoryUserConfig.ADMIN_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "userId": %d,
								  "cityId": %d,
								  "vehicleType": "BIKE"
								}
								""".formatted(partnerUserId, cityId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.userId").value(partnerUserId))
				.andExpect(jsonPath("$.vehicleType").value("BIKE"));
	}

	private Long createCity() {
		com.vaibhav.fooddelivery.domain.model.City city = new com.vaibhav.fooddelivery.domain.model.City();
		city.setName("Bengaluru");
		city.setState("Karnataka");
		city.setCountry("IN");
		return cityRepository.save(city).getId();
	}

	private Long createUser(String username, Role role) {
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash("hash");
		user.setDisplayName(username);
		user.setRole(role);
		return userRepository.save(user).getId();
	}
}
