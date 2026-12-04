package com.maidbooking.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.exception.ConflictException;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.service.booking.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:maid-booking-flow;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class MaidBookingFlowTest {

    private static final AtomicLong GOVERNMENT_ID = new AtomicLong(800000000000L);
    private static final LocalDate MONDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
    private static final LocalDate FRIDAY = MONDAY.plusDays(4);
    private static final LocalDateTime MONDAY_10_AM = MONDAY.atTime(10, 0);
    private static final LocalDateTime MONDAY_12_PM = MONDAY.atTime(12, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingService bookingService;

    @Test
    void onboardsMaid() throws Exception {
        createMaid("Onboard", nextGovernmentId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void rejectsMaidWithSameGovernmentIdTwice() throws Exception {
        String governmentId = nextGovernmentId();
        createMaid("First", governmentId).andExpect(status().isCreated());

        createMaid("Second", governmentId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("a maid with this governmentId is already onboarded"));
    }

    @Test
    void rejectsInvalidOnboardingRequest() throws Exception {
        createMaid("Invalid", "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("governmentId must be a 12 digit Aadhaar number"));
    }

    @Test
    void searchFindsOnboardedMaidWhoIsFree() throws Exception {
        long maidId = onboardMaid("SearchFree");

        searchMaids("SearchFree", MONDAY_10_AM, MONDAY_12_PM)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) maidId)));
    }

    @Test
    void searchSkipsMaidAfterSheIsBooked() throws Exception {
        long maidId = onboardMaid("SearchBooked");
        bookScheduled(maidId, MONDAY_10_AM, 120).andExpect(status().isCreated());

        searchMaids("SearchBooked", MONDAY_10_AM, MONDAY_12_PM)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem((int) maidId))));
    }

    @Test
    void booksScheduledVisit() throws Exception {
        long maidId = onboardMaid("Scheduled");

        bookScheduled(maidId, MONDAY_10_AM, 120)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.totalAmount").value(500.0))
                .andExpect(jsonPath("$.holdExpiresAt").isString())
                .andExpect(jsonPath("$.visits", hasSize(1)))
                .andExpect(jsonPath("$.visits[0].startTime").value(MONDAY_10_AM.toString() + ":00"))
                .andExpect(jsonPath("$.visits[0].amount").value(500.0));
    }

    @Test
    void rejectsSecondBookingForTheSameSlot() throws Exception {
        long maidId = onboardMaid("DoubleBooked");
        bookScheduled(maidId, MONDAY_10_AM, 120).andExpect(status().isCreated());

        bookScheduled(maidId, MONDAY_10_AM.plusHours(1), 60)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("maid " + maidId + " is already booked between " + MONDAY_10_AM.plusHours(1) + " and " + MONDAY_12_PM));
    }

    @Test
    void allowsBookingRightAfterAnotherVisitEnds() throws Exception {
        long maidId = onboardMaid("BackToBack");
        bookScheduled(maidId, MONDAY_10_AM, 120).andExpect(status().isCreated());

        bookScheduled(maidId, MONDAY_12_PM, 60).andExpect(status().isCreated());
    }

    @Test
    void rejectsBookingOutsideWorkingHours() throws Exception {
        long maidId = onboardMaid("LateShift");
        LocalDateTime monday6Pm = MONDAY.atTime(18, 0);

        bookScheduled(maidId, monday6Pm, 60)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("maid " + maidId + " does not work from " + monday6Pm + " to " + monday6Pm.plusHours(1)));
    }

    @Test
    void rejectsBookingForUnknownMaid() throws Exception {
        bookScheduled(999_999L, MONDAY_10_AM, 60)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("maid 999999 not found"));
    }

    @Test
    void rejectsBookingForServiceMaidDoesNotOffer() throws Exception {
        long maidId = onboardMaid("NoCooking");

        book(new BookMaidRequest("customer-1", maidId, ServiceType.COOKING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("maid " + maidId + " does not offer COOKING"));
    }

    @Test
    void rejectsInvalidBookingRequest() throws Exception {
        book(new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.SCHEDULED, null, 60, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("startTime is required for SCHEDULED and RECURRING bookings, and not allowed for INSTANT bookings"));
    }

    @Test
    void booksRecurringVisitsForEveryWeekday() throws Exception {
        long maidId = onboardMaid("Recurring");

        book(new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * MON-FRI", FRIDAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(1250.0))
                .andExpect(jsonPath("$.visits", hasSize(5)));
    }

    @Test
    void rejectsWholeRecurringBookingWhenOneVisitClashes() throws Exception {
        long maidId = onboardMaid("RecurringClash");
        LocalDateTime wednesday10Am = MONDAY_10_AM.plusDays(2);
        bookScheduled(maidId, wednesday10Am, 60).andExpect(status().isCreated());

        book(new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * MON-FRI", FRIDAY))
                .andExpect(status().isConflict());

        bookScheduled(maidId, MONDAY_10_AM, 60).andExpect(status().isCreated());
    }

    @Test
    void brokenJsonGetsAReadableMessage() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\": \"customer-1\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("request body is not valid JSON"));
    }

    @Test
    void unknownValueInBodyListsTheAllowedValues() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"customer-1\",\"maidId\":1,\"serviceType\":\"CLEANING\",\"bookingType\":\"MONTHLY\",\"durationInMinutes\":60}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("bookingType has an invalid value MONTHLY, allowed values are [INSTANT, SCHEDULED, RECURRING]"));
    }

    @Test
    void unknownValueInSearchListsTheAllowedValues() throws Exception {
        mockMvc.perform(get("/api/maids/search")
                        .param("date", "2026-12-14")
                        .param("serviceTypes", "CLEANING,GARDENING"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("serviceTypes has an invalid value CLEANING,GARDENING, allowed values are [CLEANING, COOKING, DISHWASHING]"));
    }

    @Test
    void onlyOneOfManySimultaneousBookingsForTheSameSlotWins() throws Exception {
        long maidId = onboardMaid("Concurrent");
        BookMaidRequest request = new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null);
        int callers = 5;
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(callers);

        List<Future<Boolean>> results = new ArrayList<>();
        for (int caller = 0; caller < callers; caller++) {
            Callable<Boolean> booking = () -> {
                startTogether.await();
                try {
                    bookingService.bookMaid(request);
                    return true;
                } catch (ConflictException exception) {
                    return false;
                }
            };
            results.add(executor.submit(booking));
        }
        startTogether.countDown();

        int successfulBookings = 0;
        for (Future<Boolean> result : results) {
            if (succeeded(result)) {
                successfulBookings++;
            }
        }
        executor.shutdown();

        assertThat(successfulBookings).isEqualTo(1);
    }

    private boolean succeeded(Future<Boolean> result) throws InterruptedException, ExecutionException {
        return result.get();
    }

    private long onboardMaid(String name) throws Exception {
        String body = createMaid(name, nextGovernmentId())
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode maid = objectMapper.readTree(body);
        return maid.get("id").asLong();
    }

    private ResultActions createMaid(String name, String governmentId) throws Exception {
        List<Map<String, String>> weekdayHours = new ArrayList<>();
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            weekdayHours.add(Map.of("dayOfWeek", day.name(), "startTime", "09:00", "endTime", "17:00"));
        }

        Map<String, Object> request = Map.of(
                "name", name,
                "governmentId", governmentId,
                "gender", "FEMALE",
                "locality", name + "-town",
                "serviceTypes", List.of("CLEANING"),
                "pricePerHour", 250,
                "workingHours", weekdayHours);

        return mockMvc.perform(post("/api/maids")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private ResultActions searchMaids(String name, LocalDateTime startTime, LocalDateTime endTime) throws Exception {
        return mockMvc.perform(get("/api/maids/search")
                .param("localities", name + "-town")
                .param("serviceTypes", "CLEANING")
                .param("date", startTime.toLocalDate().toString())
                .param("startTime", startTime.toLocalTime().toString())
                .param("endTime", endTime.toLocalTime().toString()));
    }

    private ResultActions bookScheduled(long maidId, LocalDateTime startTime, int durationInMinutes) throws Exception {
        return book(new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, startTime, durationInMinutes, null, null));
    }

    private ResultActions book(BookMaidRequest request) throws Exception {
        return mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private String nextGovernmentId() {
        return String.valueOf(GOVERNMENT_ID.incrementAndGet());
    }
}
