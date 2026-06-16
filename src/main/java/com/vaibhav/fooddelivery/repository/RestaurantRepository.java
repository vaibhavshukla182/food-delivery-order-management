package com.vaibhav.fooddelivery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.model.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

	List<Restaurant> findByCityId(Long cityId);

	Optional<Restaurant> findByOwnerId(Long ownerId);
}
