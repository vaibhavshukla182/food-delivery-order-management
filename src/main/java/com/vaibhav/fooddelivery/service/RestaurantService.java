package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.CreateRestaurantRequest;
import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.RestaurantResponse;
import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.UpdateRestaurantRequest;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.RestaurantRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;

@Service
public class RestaurantService {

	private final RestaurantRepository restaurantRepository;
	private final CityService cityService;
	private final UserRepository userRepository;

	public RestaurantService(
			RestaurantRepository restaurantRepository,
			CityService cityService,
			UserRepository userRepository) {
		this.restaurantRepository = restaurantRepository;
		this.cityService = cityService;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<RestaurantResponse> findAll(Long cityId) {
		List<Restaurant> restaurants;
		if (cityId == null) {
			restaurants = restaurantRepository.findByActiveTrue();
		} else {
			cityService.getCity(cityId);
			restaurants = restaurantRepository.findByCityIdAndActiveTrue(cityId);
		}
		return restaurants.stream()
				.map(RestaurantResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public RestaurantResponse findById(Long id) {
		return RestaurantResponse.from(getRestaurant(id));
	}

	@Transactional
	public RestaurantResponse create(CreateRestaurantRequest request) {
		City city = cityService.getCity(request.cityId());
		User owner = getUserWithRole(request.ownerUserId(), Role.RESTAURANT_OWNER);
		ensureOwnerAvailable(owner.getId(), null);

		Restaurant restaurant = new Restaurant();
		restaurant.setActive(true);
		apply(restaurant, city, owner, request.name(), request.address());

		return RestaurantResponse.from(restaurantRepository.save(restaurant));
	}

	@Transactional
	public RestaurantResponse update(Long id, UpdateRestaurantRequest request) {
		Restaurant restaurant = getRestaurant(id);
		City city = cityService.getCity(request.cityId());
		User owner = getUserWithRole(request.ownerUserId(), Role.RESTAURANT_OWNER);
		ensureOwnerAvailable(owner.getId(), restaurant.getId());

		apply(restaurant, city, owner, request.name(), request.address());
		restaurant.setActive(request.active());

		return RestaurantResponse.from(restaurant);
	}

	@Transactional
	public void delete(Long id) {
		Restaurant restaurant = getRestaurant(id);
		restaurant.setActive(false);
	}

	private Restaurant getRestaurant(Long id) {
		return restaurantRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", id));
	}

	private User getUserWithRole(Long userId, Role role) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User", userId));
		if (user.getRole() != role) {
			throw new ConflictException(
					"INVALID_USER_ROLE",
					"User " + userId + " must have role " + role.name());
		}
		return user;
	}

	private void ensureOwnerAvailable(Long ownerId, Long currentRestaurantId) {
		restaurantRepository.findByOwnerId(ownerId)
				.filter(existing -> !existing.getId().equals(currentRestaurantId))
				.ifPresent(existing -> {
					throw new ConflictException(
							"OWNER_ALREADY_ASSIGNED",
							"User " + ownerId + " already owns restaurant " + existing.getId());
				});
	}

	private void apply(Restaurant restaurant, City city, User owner, String name, String address) {
		restaurant.setCity(city);
		restaurant.setOwner(owner);
		restaurant.setName(name);
		restaurant.setAddress(address);
	}
}
