package com.vaibhav.fooddelivery.domain;

public enum Role {
	ADMIN,
	RESTAURANT_OWNER,
	CUSTOMER,
	DELIVERY_PARTNER;

	public String authority() {
		return "ROLE_" + name();
	}
}
