package com.maidbooking.service.booking.strategy;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.BookingType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BookingStrategyFactory {

    private final List<BookingStrategy> strategies;

    public BookingStrategy getStrategy(BookingType bookingType) {
        return strategies.stream()
                .filter(strategy -> strategy.getBookingType() == bookingType)
                .findFirst()
                .orElseThrow(() -> new InvalidRequestException("booking type " + bookingType + " is not supported"));
    }
}
