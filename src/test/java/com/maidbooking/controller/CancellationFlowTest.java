package com.maidbooking.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.event.factory.EventPublisher;
import com.maidbooking.event.factory.EventPublisherFactory;
import com.maidbooking.mock.MockPaymentGateway;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.entity.Refund;
import com.maidbooking.model.enums.RefundStatus;
import com.maidbooking.model.enums.BookingPlanStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.CancellationScope;
import com.maidbooking.model.enums.PaymentType;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.request.CancelBookingRequest;
import com.maidbooking.model.request.MakePaymentRequest;
import com.maidbooking.model.response.PaymentGatewayResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.repository.RefundRepository;
import com.maidbooking.service.cancellation.CancellationService;
import com.maidbooking.service.payment.RefundPaymentService;
import com.maidbooking.service.refund.RefundRelayJob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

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
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:cancellation-flow;DB_CLOSE_DELAY=-1", "booking.event.relay-interval=1h"})
@AutoConfigureMockMvc
class CancellationFlowTest {

    private static final AtomicLong GOVERNMENT_ID = new AtomicLong(500000000000L);
    private static final LocalDate MONDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
    private static final LocalDateTime MONDAY_10_AM = MONDAY.atTime(10, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CancellationService cancellationService;

    @Autowired
    private BookingPlanRepository bookingPlanRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private RefundRelayJob refundRelayJob;

    @Autowired
    private RefundPaymentService refundPaymentService;

    @MockitoBean
    private EventPublisherFactory eventPublisherFactory;

    @MockitoBean
    private EventPublisher eventPublisher;

    private MockedStatic<MockPaymentGateway> mockPaymentGateway;

    @BeforeEach
    void gatewayAlwaysCharges() {
        mockPaymentGateway = mockStatic(MockPaymentGateway.class);
        mockPaymentGateway.when(() -> MockPaymentGateway.initiatePayment(any())).thenAnswer(invocation -> new PaymentGatewayResponse(PaymentStatus.SUCCESS, "MOCK-" + UUID.randomUUID()));
        when(eventPublisherFactory.eventPublisher()).thenReturn(eventPublisher);
    }

    @AfterEach
    void releaseGateway() {
        mockPaymentGateway.close();
    }

    @Test
    void cancelsOneVisitOfARecurringPlanAndRefundsIt() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long tuesdayVisitId = plan.get("visits").get(1).get("id").asLong();

        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, tuesdayVisitId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingPlanStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.cancelledVisitIds", contains((int) tuesdayVisitId)))
                .andExpect(jsonPath("$.refundAmount").value(250.0));
    }

    @Test
    void terminatesTheWholePlanAndRefundsEveryVisit() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));

        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, plan.get("id").asLong()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingPlanStatus").value("TERMINATED"))
                .andExpect(jsonPath("$.cancelledVisitIds.length()").value(5))
                .andExpect(jsonPath("$.refundAmount").value(1250.0));
    }

    @Test
    void savesOneRefundForTheWholeCancelAndProcessingPaysItOut() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long bookingPlanId = plan.get("id").asLong();

        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, bookingPlanId)).andExpect(status().isOk());

        assertThat(refundsOf(bookingPlanId)).hasSize(1);
        assertThat(refundsOf(bookingPlanId)).extracting(Refund::getStatus).containsOnly(RefundStatus.PENDING);
        assertThat(refundsOf(bookingPlanId).get(0).getBookingVisitIds()).hasSize(5).doesNotHaveDuplicates();
        assertThat(refundsOf(bookingPlanId)).extracting(Refund::getQueuedAt).containsOnlyNulls();

        for (Refund refund : refundsOf(bookingPlanId)) {
            refundPaymentService.processRefund(refund.getId());
        }

        for (Refund refund : refundsOf(bookingPlanId)) {
            Payment refundPayment = paymentRepository.findById(refund.getPaymentId()).orElseThrow();
            assertThat(refundPayment.getType()).isEqualTo(PaymentType.REFUND);
            assertThat(refundPayment.getAmount()).isEqualByComparingTo("1250");
            assertThat(refundPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        }
        assertThat(refundsOf(bookingPlanId)).extracting(Refund::getStatus).containsOnly(RefundStatus.REFUNDED);
    }

    @Test
    void claimingARefundLoadedBeforeTheRelayMarkKeepsTheMark() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long bookingPlanId = plan.get("id").asLong();
        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, plan.get("visits").get(0).get("id").asLong())).andExpect(status().isOk());
        Long refundId = refundsOf(bookingPlanId).get(0).getId();
        TransactionTemplate relayTransaction = new TransactionTemplate(transactionManager);
        relayTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transactionTemplate.executeWithoutResult(status -> {
            Refund loadedRefund = refundRepository.findById(refundId).orElseThrow();
            relayTransaction.executeWithoutResult(relayStatus -> refundRepository.markQueued(refundId, LocalDateTime.now()));
            loadedRefund.setStatus(RefundStatus.PAYMENT_IN_PROGRESS);
        });

        Refund savedRefund = refundRepository.findById(refundId).orElseThrow();
        assertThat(savedRefund.getStatus()).isEqualTo(RefundStatus.PAYMENT_IN_PROGRESS);
        assertThat(savedRefund.getQueuedAt()).isNotNull();
    }

    @Test
    void relayQueuesEachPendingRefundOnceAndMarksIt() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long bookingPlanId = plan.get("id").asLong();
        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, bookingPlanId)).andExpect(status().isOk());

        refundRelayJob.relayPendingRefunds();
        refundRelayJob.relayPendingRefunds();

        for (Refund refund : refundsOf(bookingPlanId)) {
            verify(eventPublisher, times(1)).publish(new RefundRequestedEvent(refund.getId()));
            assertThat(refund.getQueuedAt()).isNotNull();
            assertThat(refund.getStatus()).isEqualTo(RefundStatus.PENDING);
        }
    }

    @Test
    void cancelledSlotCanBeBookedAgain() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(scheduledMonday(maidId));
        long visitId = plan.get("visits").get(0).get("id").asLong();

        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, visitId)).andExpect(status().isOk());

        book(scheduledMonday(maidId)).andExpect(status().isCreated());
    }

    @Test
    void restOfAPartlyCancelledPlanStillBlocksTheMaid() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long mondayVisitId = plan.get("visits").get(0).get("id").asLong();

        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, mondayVisitId)).andExpect(status().isOk());

        book(new BookMaidRequest("customer-2", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM.plusDays(1), 60, null, null))
                .andExpect(status().isConflict());
        book(new BookMaidRequest("customer-2", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null))
                .andExpect(status().isCreated());
    }

    @Test
    void cancellingTheSameVisitTwiceCancelsNothingTheSecondTime() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        CancelBookingRequest request = new CancelBookingRequest(CancellationScope.SINGLE_VISIT, plan.get("visits").get(0).get("id").asLong());
        cancel(request).andExpect(status().isOk());

        cancel(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelledVisitIds").isEmpty())
                .andExpect(jsonPath("$.refundAmount").value(0));
    }

    @Test
    void anotherVisitCanBeCancelledAfterThePlanIsTerminated() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long mondayVisitId = plan.get("visits").get(0).get("id").asLong();
        long tuesdayVisitId = plan.get("visits").get(1).get("id").asLong();
        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, mondayVisitId)).andExpect(status().isOk());

        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, tuesdayVisitId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelledVisitIds", contains((int) tuesdayVisitId)));
    }

    @Test
    void terminatedPlanCannotBeCancelledAgain() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long bookingPlanId = plan.get("id").asLong();
        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, bookingPlanId)).andExpect(status().isOk());

        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, bookingPlanId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("booking plan " + bookingPlanId + " is TERMINATED, only CONFIRMED plans can be cancelled"));
    }

    @Test
    void unpaidPlanCannotBeCancelled() throws Exception {
        long maidId = onboardMaid();
        long bookingPlanId = idOf(book(scheduledMonday(maidId)).andReturn().getResponse().getContentAsString());

        cancel(new CancelBookingRequest(CancellationScope.WHOLE_PLAN, bookingPlanId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("booking plan " + bookingPlanId + " is RESERVED, only CONFIRMED plans can be cancelled"));
    }

    @Test
    void requestWithoutIdIsRejected() throws Exception {
        cancel(new CancelBookingRequest(CancellationScope.SINGLE_VISIT, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("id is required"));
    }

    @Test
    void onlyOneOfManySimultaneousCancelsOfTheSameVisitWins() throws Exception {
        long maidId = onboardMaid();
        JsonNode plan = bookAndPay(recurringWeekdays(maidId));
        long bookingPlanId = plan.get("id").asLong();
        CancelBookingRequest request = new CancelBookingRequest(CancellationScope.SINGLE_VISIT, plan.get("visits").get(0).get("id").asLong());
        int callers = 5;
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(callers);

        List<Future<Boolean>> results = new ArrayList<>();
        for (int caller = 0; caller < callers; caller++) {
            Callable<Boolean> cancellation = () -> {
                startTogether.await();
                return !cancellationService.cancel(request).cancelledVisitIds().isEmpty();
            };
            results.add(executor.submit(cancellation));
        }
        startTogether.countDown();

        int successfulCancels = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                successfulCancels++;
            }
        }
        executor.shutdown();

        assertThat(successfulCancels).isEqualTo(1);
        assertThat(refundRepository.findAll()).filteredOn(refund -> refund.getBookingPlanId() == bookingPlanId).hasSize(1);
    }

    private JsonNode bookAndPay(BookMaidRequest request) throws Exception {
        JsonNode plan = objectMapper.readTree(book(request).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MakePaymentRequest(plan.get("id").asLong(), PaymentMethod.UPI))))
                .andExpect(status().isCreated());
        assertThat(statusOf(plan.get("id").asLong())).isEqualTo(BookingPlanStatus.CONFIRMED);
        return plan;
    }

    private BookMaidRequest recurringWeekdays(long maidId) {
        return new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.RECURRING, MONDAY_10_AM, 60, "0 0 10 * * MON-FRI", MONDAY.plusDays(4));
    }

    private BookMaidRequest scheduledMonday(long maidId) {
        return new BookMaidRequest("customer-1", maidId, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null);
    }

    private ResultActions book(BookMaidRequest request) throws Exception {
        return mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private ResultActions cancel(CancelBookingRequest request) throws Exception {
        return mockMvc.perform(post("/api/cancellations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }

    private long idOf(String body) throws Exception {
        return objectMapper.readTree(body).get("id").asLong();
    }

    private List<Refund> refundsOf(long bookingPlanId) {
        return refundRepository.findAll().stream().filter(refund -> refund.getBookingPlanId() == bookingPlanId).toList();
    }

    private BookingPlanStatus statusOf(long bookingPlanId) {
        return transactionTemplate.execute(status -> bookingPlanRepository.findById(bookingPlanId).map(BookingPlan::getStatus).orElseThrow());
    }

    private long onboardMaid() throws Exception {
        List<Map<String, String>> weekdayHours = new ArrayList<>();
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            weekdayHours.add(Map.of("dayOfWeek", day.name(), "startTime", "09:00", "endTime", "17:00"));
        }

        Map<String, Object> request = Map.of(
                "name", "Canceller",
                "governmentId", String.valueOf(GOVERNMENT_ID.incrementAndGet()),
                "gender", "FEMALE",
                "locality", "Canceltown",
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
}
