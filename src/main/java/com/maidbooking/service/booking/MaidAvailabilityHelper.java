package com.maidbooking.service.booking;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.repository.BookingPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class MaidAvailabilityHelper {

    private final BookingPlanRepository bookingPlanRepository;

    public void isAvailable(Maid maid, LocalDateTime startTime, LocalDateTime endTime) {

        boolean endsOnSameDay = startTime.toLocalDate().equals(endTime.toLocalDate());
        boolean insideWorkingHours = maid.getWorkingHours().stream()
                .anyMatch(hours -> {
                    boolean isSameDay = hours.getDayOfWeek() == startTime.getDayOfWeek();
                    boolean startsAfterShiftStart = hours.getStartTime().isBefore(startTime.toLocalTime()) || hours.getStartTime().equals(startTime.toLocalTime());
                    boolean endsBeforeShiftEnd = hours.getEndTime().isAfter(endTime.toLocalTime()) || hours.getEndTime().equals(endTime.toLocalTime());
                    return isSameDay && startsAfterShiftStart && endsBeforeShiftEnd;
                });

        if (!endsOnSameDay || !insideWorkingHours) {
            throw new ConflictException("maid " + maid.getId() + " does not work from " + startTime + " to " + endTime);
        }

        long activeVisitCount = bookingPlanRepository.countBookingVisitByAvailableMaidByTimeRange(maid.getId(), startTime, endTime, LocalDateTime.now());

        if (activeVisitCount > 0) {
            throw new ConflictException("maid " + maid.getId() + " is already booked between " + startTime + " and " + endTime);
        }
    }
}
