package com.vaibhav.fooddelivery.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.admin.CityDtos.CityResponse;
import com.vaibhav.fooddelivery.dto.admin.CityDtos.CreateCityRequest;
import com.vaibhav.fooddelivery.dto.admin.CityDtos.UpdateCityRequest;
import com.vaibhav.fooddelivery.service.CityService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/cities")
public class CityController {

	private final CityService cityService;

	public CityController(CityService cityService) {
		this.cityService = cityService;
	}

	@GetMapping
	public List<CityResponse> findAll() {
		return cityService.findAll();
	}

	@GetMapping("/{id}")
	public CityResponse findById(@PathVariable Long id) {
		return cityService.findById(id);
	}

	@PostMapping
	public ResponseEntity<CityResponse> create(@Valid @RequestBody CreateCityRequest request) {
		CityResponse response = cityService.create(request);
		return ResponseEntity.created(URI.create("/api/v1/cities/" + response.id()))
				.body(response);
	}

	@PutMapping("/{id}")
	public CityResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCityRequest request) {
		return cityService.update(id, request);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		cityService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
