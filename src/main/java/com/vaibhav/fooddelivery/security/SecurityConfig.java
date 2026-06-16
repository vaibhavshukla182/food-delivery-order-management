package com.vaibhav.fooddelivery.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	static final String API = "/api/v1";

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JsonAuthenticationEntryPoint authenticationEntryPoint,
			JsonAccessDeniedHandler accessDeniedHandler) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.httpBasic(httpBasic -> {})
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint(authenticationEntryPoint)
						.accessDeniedHandler(accessDeniedHandler))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, API + "/auth/register").permitAll()

						.requestMatchers(HttpMethod.POST, API + "/cities").hasRole("ADMIN")
						.requestMatchers(HttpMethod.PUT, API + "/cities/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, API + "/cities/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.GET, API + "/cities/**").authenticated()

						.requestMatchers(HttpMethod.POST, API + "/delivery-partners").hasRole("ADMIN")
						.requestMatchers(HttpMethod.PUT, API + "/delivery-partners/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, API + "/delivery-partners/**").hasRole("ADMIN")

						.requestMatchers(HttpMethod.POST, API + "/restaurants/*/menu").hasRole("RESTAURANT_OWNER")
						.requestMatchers(HttpMethod.PUT, API + "/restaurants/*/menu/**").hasRole("RESTAURANT_OWNER")
						.requestMatchers(HttpMethod.DELETE, API + "/restaurants/*/menu/**").hasRole("RESTAURANT_OWNER")
						.requestMatchers(HttpMethod.GET, API + "/restaurants/*/orders").hasRole("RESTAURANT_OWNER")

						.requestMatchers(HttpMethod.POST, API + "/restaurants").hasRole("ADMIN")
						.requestMatchers(HttpMethod.PUT, API + "/restaurants/*").hasRole("ADMIN")
						.requestMatchers(HttpMethod.DELETE, API + "/restaurants/*").hasRole("ADMIN")
						.requestMatchers(HttpMethod.GET, API + "/restaurants/**").authenticated()

						.requestMatchers(HttpMethod.POST, API + "/orders").hasRole("CUSTOMER")
						.requestMatchers(HttpMethod.GET, API + "/orders/me").hasRole("CUSTOMER")
						.requestMatchers(HttpMethod.POST, API + "/orders/*/cancel").hasRole("CUSTOMER")
						.requestMatchers(HttpMethod.POST, API + "/orders/*/review").hasRole("CUSTOMER")

						.requestMatchers(HttpMethod.POST, API + "/orders/*/accept").hasRole("RESTAURANT_OWNER")
						.requestMatchers(HttpMethod.POST, API + "/orders/*/reject").hasRole("RESTAURANT_OWNER")
						.requestMatchers(HttpMethod.POST, API + "/orders/*/preparing").hasRole("RESTAURANT_OWNER")

						.requestMatchers(HttpMethod.GET, API + "/delivery/available").hasRole("DELIVERY_PARTNER")
						.requestMatchers(HttpMethod.POST, API + "/delivery/assignments/*/claim")
						.hasRole("DELIVERY_PARTNER")
						.requestMatchers(HttpMethod.POST, API + "/orders/*/delivered").hasRole("DELIVERY_PARTNER")

						.requestMatchers(HttpMethod.GET, API + "/notifications/me").authenticated()
						.requestMatchers(HttpMethod.GET, API + "/orders/*").authenticated()
						.requestMatchers(API + "/**").authenticated()
						.anyRequest().permitAll())
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
