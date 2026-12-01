package com.maidbooking.model.response;

import com.maidbooking.model.entity.AvailabilityWindow;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record MaidResponse(
        String id,
        String name,
        Gender gender,
        String locality,
        Set<ServiceType> serviceTypes,
        BigDecimal pricePerHour,
        double rating,
        List<AvailabilityWindow> availabilityWindows) {
}
