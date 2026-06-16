package com.vaibhav.fooddelivery.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void postCities_withoutAuth_returns401() throws Exception {
		mockMvc.perform(post("/api/v1/cities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Bengaluru\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.CUSTOMER_USERNAME)
	void postCities_asCustomer_returns403() throws Exception {
		mockMvc.perform(post("/api/v1/cities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Bengaluru\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.ADMIN_USERNAME)
	void postCities_asAdmin_isAuthorized() throws Exception {
		mockMvc.perform(post("/api/v1/cities")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Bengaluru\"}"))
				.andExpect(status().isCreated());
	}

	@Test
	void postOrders_withoutAuth_returns401() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.CUSTOMER_USERNAME)
	void postOrders_asCustomer_isAuthorized() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.OWNER_USERNAME)
	void postOrders_asRestaurantOwner_returns403() throws Exception {
		mockMvc.perform(post("/api/v1/orders")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.OWNER_USERNAME)
	void postMenu_asRestaurantOwner_isAuthorizedBySecurityFilter() throws Exception {
		mockMvc.perform(post("/api/v1/restaurants/1/menu")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Dosa",
								  "price": 90.00,
								  "stockQuantity": 1,
								  "available": true
								}
								"""))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.ADMIN_USERNAME)
	void postMenu_asAdmin_returns403() throws Exception {
		mockMvc.perform(post("/api/v1/restaurants/1/menu")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Dosa\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.PARTNER_USERNAME)
	void getDeliveryAvailable_asPartnerWithoutProfile_returns403() throws Exception {
		mockMvc.perform(get("/api/v1/delivery/available"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithUserDetails(InMemoryUserConfig.CUSTOMER_USERNAME)
	void getDeliveryAvailable_asCustomer_returns403() throws Exception {
		mockMvc.perform(get("/api/v1/delivery/available"))
				.andExpect(status().isForbidden());
	}

	@Test
	void authRegister_isPublic() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"alice\",\"password\":\"secret123\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void getCities_withHttpBasic_isAuthorized() throws Exception {
		mockMvc.perform(get("/api/v1/cities")
						.with(httpBasic(InMemoryUserConfig.CUSTOMER_USERNAME, InMemoryUserConfig.DEFAULT_PASSWORD)))
				.andExpect(status().isOk());
	}
}
