package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.model.MenuItem;
import com.vaibhav.fooddelivery.domain.model.Restaurant;
import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.CreateMenuItemRequest;
import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.MenuItemResponse;
import com.vaibhav.fooddelivery.dto.restaurant.MenuItemDtos.UpdateMenuItemRequest;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.MenuItemRepository;

@Service
public class MenuItemService {

	private final MenuItemRepository menuItemRepository;
	private final RestaurantOwnerAccessService ownerAccessService;

	public MenuItemService(MenuItemRepository menuItemRepository, RestaurantOwnerAccessService ownerAccessService) {
		this.menuItemRepository = menuItemRepository;
		this.ownerAccessService = ownerAccessService;
	}

	@Transactional(readOnly = true)
	public List<MenuItemResponse> findByRestaurant(Long restaurantId) {
		return menuItemRepository.findByRestaurantId(restaurantId).stream()
				.map(MenuItemResponse::from)
				.toList();
	}

	@Transactional
	public MenuItemResponse create(Long restaurantId, CreateMenuItemRequest request) {
		Restaurant restaurant = ownerAccessService.getOwnedRestaurant(restaurantId);
		MenuItem item = new MenuItem();
		item.setRestaurant(restaurant);
		apply(item, request.name(), request.description(), request.price(), request.stockQuantity(), request.available());
		return MenuItemResponse.from(menuItemRepository.save(item));
	}

	@Transactional
	public MenuItemResponse update(Long restaurantId, Long menuItemId, UpdateMenuItemRequest request) {
		ownerAccessService.getOwnedRestaurant(restaurantId);
		MenuItem item = getMenuItem(restaurantId, menuItemId);
		apply(item, request.name(), request.description(), request.price(), request.stockQuantity(), request.available());
		return MenuItemResponse.from(item);
	}

	@Transactional
	public void delete(Long restaurantId, Long menuItemId) {
		ownerAccessService.getOwnedRestaurant(restaurantId);
		menuItemRepository.delete(getMenuItem(restaurantId, menuItemId));
	}

	private MenuItem getMenuItem(Long restaurantId, Long menuItemId) {
		return menuItemRepository.findByIdAndRestaurantId(menuItemId, restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Menu item", menuItemId));
	}

	private void apply(
			MenuItem item,
			String name,
			String description,
			java.math.BigDecimal price,
			int stockQuantity,
			boolean available) {
		item.setName(name);
		item.setDescription(description);
		item.setPrice(price);
		item.setStockQuantity(stockQuantity);
		item.setAvailable(available);
	}
}
