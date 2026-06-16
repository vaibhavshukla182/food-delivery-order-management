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

import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.CreateMenuItemRequest;
import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.MenuItemResponse;
import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.UpdateMenuItemRequest;
import com.vaibhav.fooddelivery.service.MenuItemService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/restaurants/{restaurantId}/menu")
public class MenuItemController {

	private final MenuItemService menuItemService;

	public MenuItemController(MenuItemService menuItemService) {
		this.menuItemService = menuItemService;
	}

	@GetMapping
	public List<MenuItemResponse> findByRestaurant(@PathVariable Long restaurantId) {
		return menuItemService.findByRestaurant(restaurantId);
	}

	@PostMapping
	public ResponseEntity<MenuItemResponse> create(
			@PathVariable Long restaurantId,
			@Valid @RequestBody CreateMenuItemRequest request) {
		MenuItemResponse response = menuItemService.create(restaurantId, request);
		return ResponseEntity.created(URI.create("/api/v1/restaurants/" + restaurantId + "/menu/" + response.id()))
				.body(response);
	}

	@PutMapping("/{menuItemId}")
	public MenuItemResponse update(
			@PathVariable Long restaurantId,
			@PathVariable Long menuItemId,
			@Valid @RequestBody UpdateMenuItemRequest request) {
		return menuItemService.update(restaurantId, menuItemId, request);
	}

	@DeleteMapping("/{menuItemId}")
	public ResponseEntity<Void> delete(@PathVariable Long restaurantId, @PathVariable Long menuItemId) {
		menuItemService.delete(restaurantId, menuItemId);
		return ResponseEntity.noContent().build();
	}
}
