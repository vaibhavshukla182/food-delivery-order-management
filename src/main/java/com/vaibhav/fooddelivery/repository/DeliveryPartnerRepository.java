package com.vaibhav.fooddelivery.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vaibhav.fooddelivery.domain.model.DeliveryPartner;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {

	List<DeliveryPartner> findByCityIdAndActiveTrue(Long cityId);

	Optional<DeliveryPartner> findByUserId(Long userId);
}
