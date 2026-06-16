package com.vaibhav.fooddelivery.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.enums.VehicleType;
import com.vaibhav.fooddelivery.domain.model.City;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.CreateDeliveryPartnerRequest;
import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.DeliveryPartnerResponse;
import com.vaibhav.fooddelivery.dto.admin.DeliveryPartnerDtos.UpdateDeliveryPartnerRequest;
import com.vaibhav.fooddelivery.exception.ConflictException;
import com.vaibhav.fooddelivery.exception.ResourceNotFoundException;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;

@Service
public class DeliveryPartnerService {

	private final DeliveryPartnerRepository deliveryPartnerRepository;
	private final CityService cityService;
	private final UserRepository userRepository;

	public DeliveryPartnerService(
			DeliveryPartnerRepository deliveryPartnerRepository,
			CityService cityService,
			UserRepository userRepository) {
		this.deliveryPartnerRepository = deliveryPartnerRepository;
		this.cityService = cityService;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<DeliveryPartnerResponse> findAll(Long cityId) {
		List<DeliveryPartner> partners = cityId == null
				? deliveryPartnerRepository.findAll()
				: deliveryPartnerRepository.findByCityIdAndActiveTrue(cityId);
		return partners.stream()
				.map(DeliveryPartnerResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public DeliveryPartnerResponse findById(Long id) {
		return DeliveryPartnerResponse.from(getDeliveryPartner(id));
	}

	@Transactional
	public DeliveryPartnerResponse create(CreateDeliveryPartnerRequest request) {
		City city = cityService.getCity(request.cityId());
		User user = getUserWithRole(request.userId());
		ensureUserAvailable(user.getId(), null);

		DeliveryPartner partner = new DeliveryPartner();
		partner.setActive(true);
		apply(partner, user, city, request.vehicleType());

		return DeliveryPartnerResponse.from(deliveryPartnerRepository.save(partner));
	}

	@Transactional
	public DeliveryPartnerResponse update(Long id, UpdateDeliveryPartnerRequest request) {
		DeliveryPartner partner = getDeliveryPartner(id);
		City city = cityService.getCity(request.cityId());
		User user = getUserWithRole(request.userId());
		ensureUserAvailable(user.getId(), partner.getId());

		apply(partner, user, city, request.vehicleType());
		partner.setActive(request.active());

		return DeliveryPartnerResponse.from(partner);
	}

	@Transactional
	public void delete(Long id) {
		DeliveryPartner partner = getDeliveryPartner(id);
		partner.setActive(false);
	}

	private DeliveryPartner getDeliveryPartner(Long id) {
		return deliveryPartnerRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Delivery partner", id));
	}

	private User getUserWithRole(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User", userId));
		if (user.getRole() != Role.DELIVERY_PARTNER) {
			throw new ConflictException(
					"INVALID_USER_ROLE",
					"User " + userId + " must have role " + Role.DELIVERY_PARTNER.name());
		}
		return user;
	}

	private void ensureUserAvailable(Long userId, Long currentPartnerId) {
		deliveryPartnerRepository.findByUserId(userId)
				.filter(existing -> !existing.getId().equals(currentPartnerId))
				.ifPresent(existing -> {
					throw new ConflictException(
							"DELIVERY_PARTNER_ALREADY_EXISTS",
							"User " + userId + " is already linked to delivery partner " + existing.getId());
				});
	}

	private void apply(DeliveryPartner partner, User user, City city, VehicleType vehicleType) {
		partner.setUser(user);
		partner.setCity(city);
		partner.setVehicleType(vehicleType);
	}
}
