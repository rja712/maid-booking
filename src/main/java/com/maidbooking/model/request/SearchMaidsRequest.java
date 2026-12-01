package com.maidbooking.model.request;

import com.maidbooking.model.enums.Gender;
import com.maidbooking.model.enums.ServiceType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SearchMaidsRequest(
        String locality,
        ServiceType serviceType,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Double minRating,
        BigDecimal maxPricePerHour,
        Gender gender) {
}
