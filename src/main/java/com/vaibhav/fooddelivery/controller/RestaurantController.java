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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.CreateRestaurantRequest;
import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.RestaurantResponse;
import com.vaibhav.fooddelivery.dto.admin.RestaurantDtos.UpdateRestaurantRequest;
import com.vaibhav.fooddelivery.service.RestaurantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/restaurants")
public class RestaurantController {

	private final RestaurantService restaurantService;

	public RestaurantController(RestaurantService restaurantService) {
		this.restaurantService = restaurantService;
	}

	@GetMapping
	public List<RestaurantResponse> findAll(@RequestParam(required = false) Long cityId) {
		return restaurantService.findAll(cityId);
	}

	@GetMapping("/{id}")
	public RestaurantResponse findById(@PathVariable Long id) {
		return restaurantService.findById(id);
	}

	@PostMapping
	public ResponseEntity<RestaurantResponse> create(@Valid @RequestBody CreateRestaurantRequest request) {
		RestaurantResponse response = restaurantService.create(request);
		return ResponseEntity.created(URI.create("/api/v1/restaurants/" + response.id()))
				.body(response);
	}

	@PutMapping("/{id}")
	public RestaurantResponse update(@PathVariable Long id, @Valid @RequestBody UpdateRestaurantRequest request) {
		return restaurantService.update(id, request);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		restaurantService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
