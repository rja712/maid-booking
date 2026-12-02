package com.maidbooking.model.response;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;

import java.math.BigDecimal;
import java.util.Set;

public record SearchMaidsResponse(
        Long id,
        String name,
        Gender gender,
        Set<ServiceType> serviceTypes,
        BigDecimal pricePerHour,
        double rating) {
}
