package com.maidbooking.service.booking.strategy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PlanDraft(

        String cronExpression,

        LocalDate startDate,

        LocalDate endDate,

        List<LocalDateTime> startTimes) {
}
