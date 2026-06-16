package com.vaibhav.fooddelivery.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.vaibhav.fooddelivery.domain.Role;
import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;
import com.vaibhav.fooddelivery.domain.model.User;
import com.vaibhav.fooddelivery.repository.DeliveryPartnerRepository;
import com.vaibhav.fooddelivery.repository.UserRepository;

@Service
public class DeliveryPartnerAccessService {

	private final DeliveryPartnerRepository deliveryPartnerRepository;
	private final UserRepository userRepository;

	public DeliveryPartnerAccessService(
			DeliveryPartnerRepository deliveryPartnerRepository,
			UserRepository userRepository) {
		this.deliveryPartnerRepository = deliveryPartnerRepository;
		this.userRepository = userRepository;
	}

	public DeliveryPartner getCurrentPartner() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			throw new AccessDeniedException("Authentication is required");
		}

		User user = userRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new AccessDeniedException("Authenticated user is not linked to an application user"));
		if (user.getRole() != Role.DELIVERY_PARTNER) {
			throw new AccessDeniedException("User must have role " + Role.DELIVERY_PARTNER.name());
		}

		DeliveryPartner partner = deliveryPartnerRepository.findByUserId(user.getId())
				.orElseThrow(() -> new AccessDeniedException("Delivery partner profile was not found"));
		if (!partner.isActive()) {
			throw new AccessDeniedException("Delivery partner profile is inactive");
		}
		return partner;
	}
}
