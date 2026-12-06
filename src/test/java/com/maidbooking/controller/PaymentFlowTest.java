package com.maidbooking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.exception.ConflictException;
import com.maidbooking.mock.MockPaymentGateway;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.BookingVisit;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.BookingVisitStatus;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.payment.PaymentReconciliationJob;
import com.maidbooking.service.payment.BookingPaymentService;
import com.maidbooking.service.payment.processor.UpiPaymentProcessor;
import com.maidbooking.model.response.PaymentGatewayResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.MockedStatic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.ArgumentMatchers.any;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:payment-flow;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PaymentFlowTest {

    private static final AtomicLong GOVERNMENT_ID = new AtomicLong(600000000000L);
    private static final LocalDate MONDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
    private static final LocalDateTime MONDAY_10_AM = MONDAY.atTime(10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookingPaymentService bookingPaymentService;

    @Autowired
    private BookingPlanRepository bookingPlanRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentReconciliationJob reconciliationJob;

    @Autowired
    private UpiPaymentProcessor upiProcessor;

    private MockedStatic<MockPaymentGateway> mockPaymentGateway;

    @BeforeEach
    void gatewayAlwaysCharges() {
        mockPaymentGateway = mockStatic(MockPaymentGateway.class);
        mockPaymentGateway.when(() -> MockPaymentGateway.initiatePayment(any())).thenAnswer(invocation -> new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-" + UUID.randomUUID()));
        mockPaymentGateway.when(() -> MockPaymentGateway.checkStatus(any())).thenAnswer(invocation -> new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-" + UUID.randomUUID()));
    }

    @AfterEach
    void releaseGateway() {
        mockPaymentGateway.close();
    }

    @Test
    void paysScheduledPlanAndConfirmsIt() throws Exception {
        long bookingPlanId = bookScheduledPlan();

        pay(newKey(), bookingPlanId, PaymentMethod.UPI)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.amount").value(500.0))
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        assertThat(statusOf(bookingPlanId)).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void paysAllRecurringVisitsUpfrontAndKeepsEachVisitAmount() throws Exception {
        long bookingPlanId = bookRecurringPlan();

        String body = pay(newKey(), bookingPlanId, PaymentMethod.CARD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(1250.0))
                .andReturn().getResponse().getContentAsString();
        long paymentId = objectMapper.readTree(body).get("id").asLong();

        List<BookingVisit> visits = visitsOf(bookingPlanId);
        assertThat(visits).hasSize(5);
        assertThat(visits).extracting(BookingVisit::getAmount).allSatisfy(amount -> assertThat(amount).isEqualByComparingTo("250"));
        assertThat(visits).extracting(BookingVisit::getStatus).containsOnly(BookingVisitStatus.BOOKED);
        assertThat(paymentRepository.findById(paymentId).orElseThrow().getBookingPlanId()).isEqualTo(bookingPlanId);
    }

    @Test
    void sameKeyReturnsTheSamePaymentWithoutChargingAgain() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        String key = newKey();

        String firstBody = pay(key, bookingPlanId, PaymentMethod.UPI).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String secondBody = pay(key, bookingPlanId, PaymentMethod.UPI).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(secondBody)).isEqualTo(objectMapper.readTree(firstBody));
    }

    @Test
    void secondPaymentWithNewKeyIsRejected() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        pay(newKey(), bookingPlanId, PaymentMethod.UPI).andExpect(status().isCreated());

        pay(newKey(), bookingPlanId, PaymentMethod.WALLET)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("booking plan " + bookingPlanId + " is CONFIRMED, only RESERVED plans can be paid"));
    }

    @Test
    void rejectsPaymentForUnknownPlan() throws Exception {
        pay(newKey(), 999_999L, PaymentMethod.UPI)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("booking plan 999999 not found"));
    }

    @Test
    void rejectsPaymentWithoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MakePaymentRequest(1L, PaymentMethod.UPI))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Idempotency-Key header is required"));
    }

    @Test
    void rejectsPaymentWithoutMethod() throws Exception {
        pay(newKey(), 1L, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("method is required"));
    }

    @Test
    void rejectsPaymentAfterHoldExpires() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        expireHoldOf(bookingPlanId);

        pay(newKey(), bookingPlanId, PaymentMethod.UPI)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(startsWith("booking plan " + bookingPlanId + " hold expired at")));

        assertThat(statusOf(bookingPlanId)).isEqualTo(BookingPlanStatus.RESERVED);
    }

    @Test
    void anotherCustomerCanBookTheSlotAfterHoldExpires() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        long maidId = maidOf(bookingPlanId);
        expireHoldOf(bookingPlanId);

        long secondBookingPlanId = book(new BookMaidRequest("customer-2", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 120, null, null));

        pay(newKey(), secondBookingPlanId, PaymentMethod.UPI).andExpect(status().isCreated());
    }

    @Test
    void slotStaysBlockedWhilePaymentIsInProgressEvenAfterHoldExpires() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        long maidId = maidOf(bookingPlanId);
        long paymentId = leavePaymentStuck(bookingPlanId);
        expireHoldOf(bookingPlanId);

        assertThat(statusOf(bookingPlanId)).isEqualTo(BookingPlanStatus.PAYMENT_IN_PROGRESS);
        assertThat(paymentStatusOf(paymentId)).isEqualTo(PaymentStatus.PENDING);
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookMaidRequest("customer-2", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 120, null, null))))
                .andExpect(status().isConflict());
    }

    @Test
    void retryWithSameKeyWhilePaymentIsStuckReturnsPending() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        String key = newKey();
        leavePaymentStuck(bookingPlanId, key);

        pay(key, bookingPlanId, PaymentMethod.UPI)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void reconcilerConfirmsStuckPaymentThatTheGatewayCharged() {
        long bookingPlanId = bookScheduledPlanQuietly();
        long paymentId = leavePaymentStuck(bookingPlanId);
        upiProcessor.initiatePayment(new PaymentGatewayRequest(paymentId, BigDecimal.valueOf(500)));

        reconciliationJob.reconcileStuckPayments();

        assertThat(paymentStatusOf(paymentId)).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(statusOf(bookingPlanId)).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void reconcilerChecksTheGatewayStatusAndConfirmsTheStuckPayment() {
        long bookingPlanId = bookScheduledPlanQuietly();
        long paymentId = leavePaymentStuck(bookingPlanId);

        reconciliationJob.reconcileStuckPayments();

        assertThat(paymentStatusOf(paymentId)).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(statusOf(bookingPlanId)).isEqualTo(BookingPlanStatus.CONFIRMED);
    }

    @Test
    void reconcilerSkipsPaymentCreatedInTheLastFiveMinutes() {
        long bookingPlanId = bookScheduledPlanQuietly();
        long paymentId = leavePaymentStuck(bookingPlanId);
        markPaymentAsJustCreated(paymentId);

        reconciliationJob.reconcileStuckPayments();

        assertThat(paymentStatusOf(paymentId)).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void manySimultaneousPaymentsNeverChargeThePlanTwice() throws Exception {
        long bookingPlanId = bookScheduledPlan();
        int callers = 5;
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(callers);

        List<Future<Boolean>> results = new ArrayList<>();
        for (int caller = 0; caller < callers; caller++) {
            Callable<Boolean> payment = () -> {
                startTogether.await();
                try {
                    return bookingPaymentService.pay(newKey(), new MakePaymentRequest(bookingPlanId, PaymentMethod.UPI)).status() == PaymentStatus.SUCCESS;
                } catch (ConflictException exception) {
                    return false;
                }
            };
            results.add(executor.submit(payment));
        }
        startTogether.countDown();

        int charges = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                charges++;
            }
        }
        executor.shutdown();

        assertThat(charges).isLessThanOrEqualTo(1);
    }

    private long leavePaymentStuck(long bookingPlanId) {
        return leavePaymentStuck(bookingPlanId, newKey());
    }

    private long leavePaymentStuck(long bookingPlanId, String idempotencyKey) {
        return transactionTemplate.execute(status -> {
            BookingPlan bookingPlan = bookingPlanRepository.findById(bookingPlanId).orElseThrow();
            bookingPlan.setStatus(BookingPlanStatus.PAYMENT_IN_PROGRESS);
            Payment payment = new Payment(bookingPlan, PaymentMethod.UPI, idempotencyKey);
            payment.setCreatedAt(LocalDateTime.now().minusMinutes(10));
            return paymentRepository.save(payment).getId();
        });
    }

    private void markPaymentAsJustCreated(long paymentId) {
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();
        payment.setCreatedAt(LocalDateTime.now());
        paymentRepository.save(payment);
    }

    private PaymentStatus paymentStatusOf(long paymentId) {
        return paymentRepository.findById(paymentId).orElseThrow().getStatus();
    }

    private long bookScheduledPlanQuietly() {
        try {
            return bookScheduledPlan();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private BookingPlanStatus statusOf(long bookingPlanId) {
        return transactionTemplate.execute(status -> bookingPlanRepository.findById(bookingPlanId).map(BookingPlan::getStatus).orElseThrow());
    }

    private long maidOf(long bookingPlanId) {
        return transactionTemplate.execute(status -> bookingPlanRepository.findById(bookingPlanId).orElseThrow().getMaidId());
    }

    private void expireHoldOf(long bookingPlanId) {
        transactionTemplate.executeWithoutResult(status -> bookingPlanRepository.findById(bookingPlanId).orElseThrow().setHoldExpiresAt(LocalDateTime.now().minusMinutes(1)));
    }

    private List<BookingVisit> visitsOf(long bookingPlanId) {
        return transactionTemplate.execute(status -> List.copyOf(bookingPlanRepository.findById(bookingPlanId).orElseThrow().getVisits()));
    }

    private long bookScheduledPlan() throws Exception {
        long maidId = onboardMaid();
        return book(new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 120, null, null));
    }

    private long bookRecurringPlan() throws Exception {
        long maidId = onboardMaid();
        return book(new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * MON-FRI", MONDAY.plusDays(4)));
    }

    private long book(BookMaidRequest request) throws Exception {
        String body = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    private long onboardMaid() throws Exception {
        List<Map<String, String>> weekdayHours = new ArrayList<>();
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            weekdayHours.add(Map.of("dayOfWeek", day.name(), "startTime", "09:00", "endTime", "17:00"));
        }

        Map<String, Object> request = Map.of(
                "name", "Payee",
                "governmentId", String.valueOf(GOVERNMENT_ID.incrementAndGet()),
                "gender", "FEMALE",
                "locality", "Paytown",
                "serviceTypes", List.of("CLEANING"),
                "pricePerHour", 250,
                "workingHours", weekdayHours);

        String body = mockMvc.perform(post("/api/maids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    private ResultActions pay(String idempotencyKey, long bookingPlanId, PaymentMethod method) throws Exception {
        return mockMvc.perform(post("/api/payments")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new MakePaymentRequest(bookingPlanId, method))));
    }

    private String newKey() {
        return UUID.randomUUID().toString();
    }
}
