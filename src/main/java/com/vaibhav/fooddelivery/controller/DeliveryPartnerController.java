package com.vaibhav.fooddelivery.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.CreateDeliveryPartnerRequest;
import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.DeliveryPartnerResponse;
import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.UpdateDeliveryPartnerRequest;
import com.vaibhav.fooddelivery.service.DeliveryPartnerService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/delivery-partners")
@PreAuthorize("hasRole('ADMIN')")
public class DeliveryPartnerController {

	private final DeliveryPartnerService deliveryPartnerService;

	public DeliveryPartnerController(DeliveryPartnerService deliveryPartnerService) {
		this.deliveryPartnerService = deliveryPartnerService;
	}

	@GetMapping
	public List<DeliveryPartnerResponse> findAll(@RequestParam(required = false) Long cityId) {
		return deliveryPartnerService.findAll(cityId);
	}

	@GetMapping("/{id}")
	public DeliveryPartnerResponse findById(@PathVariable Long id) {
		return deliveryPartnerService.findById(id);
	}

	@PostMapping
	public ResponseEntity<DeliveryPartnerResponse> create(@Valid @RequestBody CreateDeliveryPartnerRequest request) {
		DeliveryPartnerResponse response = deliveryPartnerService.create(request);
		return ResponseEntity.created(URI.create("/api/v1/delivery-partners/" + response.id()))
				.body(response);
	}

	@PutMapping("/{id}")
	public DeliveryPartnerResponse update(
			@PathVariable Long id,
			@Valid @RequestBody UpdateDeliveryPartnerRequest request) {
		return deliveryPartnerService.update(id, request);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		deliveryPartnerService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
