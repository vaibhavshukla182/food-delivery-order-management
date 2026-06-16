package com.vaibhav.fooddelivery.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.model.City;

public interface CityRepository extends JpaRepository<City, Long> {

	boolean existsByNameAndStateAndCountry(String name, String state, String country);
}
