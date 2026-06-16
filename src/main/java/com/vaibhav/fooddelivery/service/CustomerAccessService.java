package com.vaibhav.fooddelivery.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.repository.UserRepository;

@Service
public class CustomerAccessService {

	private final UserRepository userRepository;

	public CustomerAccessService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public User getCurrentCustomer() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			throw new AccessDeniedException("Authentication is required");
		}

		User user = userRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new AccessDeniedException("Authenticated user is not linked to an application user"));
		if (user.getRole() != Role.CUSTOMER) {
			throw new AccessDeniedException("User must have role " + Role.CUSTOMER.name());
		}
		return user;
	}
}
