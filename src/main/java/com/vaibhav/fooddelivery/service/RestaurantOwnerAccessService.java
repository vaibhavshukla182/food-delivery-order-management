package com.vaibhav.fooddelivery.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;

@Service
public class RestaurantOwnerAccessService {

	private final RestaurantRepository restaurantRepository;
	private final UserRepository userRepository;

	public RestaurantOwnerAccessService(RestaurantRepository restaurantRepository, UserRepository userRepository) {
		this.restaurantRepository = restaurantRepository;
		this.userRepository = userRepository;
	}

	public Restaurant getOwnedRestaurant(Long restaurantId) {
		Restaurant restaurant = restaurantRepository.findById(restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
		User currentUser = getCurrentUser();
		if (!restaurant.getOwner().getId().equals(currentUser.getId())) {
			throw new AccessDeniedException("You can only manage your own restaurant");
		}
		return restaurant;
	}

	public User getCurrentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			throw new AccessDeniedException("Authentication is required");
		}

		User user = userRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new AccessDeniedException("Authenticated user is not linked to an application user"));
		if (user.getRole() != Role.RESTAURANT_OWNER) {
			throw new AccessDeniedException("User must have role " + Role.RESTAURANT_OWNER.name());
		}
		return user;
	}
}
