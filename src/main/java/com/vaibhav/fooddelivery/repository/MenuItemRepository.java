package com.vaibhav.fooddelivery.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vaibhav.fooddelivery.domain.model.MenuItem;

import jakarta.persistence.LockModeType;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

	List<MenuItem> findByRestaurantId(Long restaurantId);

	Optional<MenuItem> findByIdAndRestaurantId(Long id, Long restaurantId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select item from MenuItem item where item.id in :ids order by item.id")
	List<MenuItem> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);
}
