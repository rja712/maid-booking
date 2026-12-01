package com.maidbooking.model.request;

import com.maidbooking.model.entity.AvailabilityWindow;
import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record AddMaidRequest(
        String name,
        Gender gender,
        String locality,
        Set<ServiceType> serviceTypes,
        BigDecimal pricePerHour,
        List<AvailabilityWindow> availabilityWindows) {
}
