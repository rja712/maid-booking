package com.maidbooking.service.booking;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.WorkingHours;
import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.repository.BookingPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaidCalendarCheckerTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final LocalDateTime MONDAY_12_PM = MONDAY_10_AM.plusHours(2);

    @Mock
    private BookingPlanRepository bookingPlanRepository;

    @InjectMocks
    private MaidCalendarChecker calendarChecker;

    private Maid maid;

    @BeforeEach
    void setUp() {
        maid = new Maid();
        maid.setId(1L);
        maid.setWorkingHours(List.of(new WorkingHours(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))));
    }

    @Test
    void passesWhenSlotIsInsideWorkingHoursAndFree() {
        when(bookingPlanRepository.existsOverlappingVisit(1L, BookingStatus.ACTIVE_STATUSES, MONDAY_10_AM, MONDAY_12_PM)).thenReturn(false);

        assertThatCode(() -> calendarChecker.ensureSlotIsFree(maid, MONDAY_10_AM, MONDAY_12_PM)).doesNotThrowAnyException();
    }

    @Test
    void passesWhenSlotExactlyMatchesWorkingHours() {
        LocalDateTime shiftStart = MONDAY_10_AM.withHour(9);
        LocalDateTime shiftEnd = MONDAY_10_AM.withHour(17);
        when(bookingPlanRepository.existsOverlappingVisit(anyLong(), anyList(), any(), any())).thenReturn(false);

        assertThatCode(() -> calendarChecker.ensureSlotIsFree(maid, shiftStart, shiftEnd)).doesNotThrowAnyException();
    }

    @Test
    void rejectsSlotStartingBeforeWorkingHours() {
        assertDoesNotWork(MONDAY_10_AM.withHour(8), MONDAY_10_AM);
    }

    @Test
    void rejectsSlotEndingAfterWorkingHours() {
        assertDoesNotWork(MONDAY_10_AM.withHour(16), MONDAY_10_AM.withHour(18));
    }

    @Test
    void rejectsSlotOnDayMaidDoesNotWork() {
        assertDoesNotWork(MONDAY_10_AM.plusDays(1), MONDAY_12_PM.plusDays(1));
    }

    @Test
    void rejectsSlotThatCrossesMidnight() {
        maid.setWorkingHours(List.of(
                new WorkingHours(DayOfWeek.MONDAY, LocalTime.of(0, 0), LocalTime.of(23, 59)),
                new WorkingHours(DayOfWeek.TUESDAY, LocalTime.of(0, 0), LocalTime.of(23, 59))));

        assertDoesNotWork(MONDAY_10_AM.withHour(23), MONDAY_10_AM.plusDays(1).withHour(1));
    }

    @Test
    void rejectsSlotWhenMaidIsAlreadyBooked() {
        when(bookingPlanRepository.existsOverlappingVisit(1L, BookingStatus.ACTIVE_STATUSES, MONDAY_10_AM, MONDAY_12_PM)).thenReturn(true);

        assertThatThrownBy(() -> calendarChecker.ensureSlotIsFree(maid, MONDAY_10_AM, MONDAY_12_PM))
                .isInstanceOf(ConflictException.class)
                .hasMessage("maid 1 is already booked between " + MONDAY_10_AM + " and " + MONDAY_12_PM);
    }

    private void assertDoesNotWork(LocalDateTime startTime, LocalDateTime endTime) {
        assertThatThrownBy(() -> calendarChecker.ensureSlotIsFree(maid, startTime, endTime))
                .isInstanceOf(ConflictException.class)
                .hasMessage("maid 1 does not work from " + startTime + " to " + endTime);
        verifyNoInteractions(bookingPlanRepository);
    }
}
