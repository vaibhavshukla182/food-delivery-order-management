package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.dto.admin.CityDtos.CityResponse;
import com.vaibhav.fooddelivery.dto.admin.CityDtos.CreateCityRequest;
import com.vaibhav.fooddelivery.dto.admin.CityDtos.UpdateCityRequest;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.CityRepository;

@Service
public class CityService {

	private final CityRepository cityRepository;

	public CityService(CityRepository cityRepository) {
		this.cityRepository = cityRepository;
	}

	@Transactional(readOnly = true)
	public List<CityResponse> findAll() {
		return cityRepository.findAll().stream()
				.map(CityResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public CityResponse findById(Long id) {
		return CityResponse.from(getCity(id));
	}

	@Transactional
	public CityResponse create(CreateCityRequest request) {
		City city = new City();
		apply(city, request.name(), request.state(), request.country());
		return CityResponse.from(cityRepository.save(city));
	}

	@Transactional
	public CityResponse update(Long id, UpdateCityRequest request) {
		City city = getCity(id);
		apply(city, request.name(), request.state(), request.country());
		return CityResponse.from(city);
	}

	@Transactional
	public void delete(Long id) {
		cityRepository.delete(getCity(id));
	}

	public City getCity(Long id) {
		return cityRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("City", id));
	}

	private void apply(City city, String name, String state, String country) {
		city.setName(name);
		city.setState(state);
		city.setCountry(country == null || country.isBlank() ? "IN" : country.toUpperCase());
	}
}
