package com.vaibhav.fooddelivery.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import com.vaibhav.fooddelivery.domain.Role;

@Configuration
public class InMemoryUserConfig {

	public static final String ADMIN_USERNAME = "admin";
	public static final String OWNER_USERNAME = "owner";
	public static final String CUSTOMER_USERNAME = "customer";
	public static final String PARTNER_USERNAME = "partner";
	public static final String PARTNER_TWO_USERNAME = "partner2";
	public static final String DEFAULT_PASSWORD = "password";

	@Bean
	UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
		UserDetails admin = User.builder()
				.username(ADMIN_USERNAME)
				.password(passwordEncoder.encode(DEFAULT_PASSWORD))
				.roles(Role.ADMIN.name())
				.build();

		UserDetails owner = User.builder()
				.username(OWNER_USERNAME)
				.password(passwordEncoder.encode(DEFAULT_PASSWORD))
				.roles(Role.RESTAURANT_OWNER.name())
				.build();

		UserDetails customer = User.builder()
				.username(CUSTOMER_USERNAME)
				.password(passwordEncoder.encode(DEFAULT_PASSWORD))
				.roles(Role.CUSTOMER.name())
				.build();

		UserDetails partner = User.builder()
				.username(PARTNER_USERNAME)
				.password(passwordEncoder.encode(DEFAULT_PASSWORD))
				.roles(Role.DELIVERY_PARTNER.name())
				.build();

		UserDetails partnerTwo = User.builder()
				.username(PARTNER_TWO_USERNAME)
				.password(passwordEncoder.encode(DEFAULT_PASSWORD))
				.roles(Role.DELIVERY_PARTNER.name())
				.build();

		return new InMemoryUserDetailsManager(admin, owner, customer, partner, partnerTwo);
	}
}
