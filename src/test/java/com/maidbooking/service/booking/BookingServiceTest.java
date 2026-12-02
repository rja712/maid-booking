package com.maidbooking.service.booking;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.exception.LockBusyException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.mapper.BookingMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.BookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.service.booking.strategy.BookingStrategy;
import com.maidbooking.service.booking.strategy.BookingStrategyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final LocalDateTime MONDAY_10_AM = LocalDateTime.of(2027, 1, 4, 10, 0);
    private static final String LOCK_KEY = "maid:1";
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2027, 1, 1, 9, 0);

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private BookingPlanRepository bookingPlanRepository;

    @Mock
    private BookingStrategyFactory strategyFactory;

    @Mock
    private BookingMapper bookingMapper;

    @Mock
    private LockProviderFactory lockProviderFactory;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private LockProvider lockProvider;

    @Mock
    private BookingStrategy strategy;

    @InjectMocks
    private BookingService bookingService;

    private final BookMaidRequest request = new BookMaidRequest("customer-1", 1L, ServiceType.CLEANING, BookingType.SCHEDULED, MONDAY_10_AM, 60, null, null);

    @BeforeEach
    void setUp() {
        when(lockProviderFactory.lockProvider()).thenReturn(lockProvider);
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
    }

    @Test
    void savesThePlanMadeByTheStrategyAndReturnsItsResponse() {
        Maid maid = maidOffering(ServiceType.CLEANING);
        BookingPlan bookingPlan = newBookingPlan();
        BookingPlan savedBookingPlan = new BookingPlan();
        BookingResponse response = new BookingResponse(10L, BookingStatus.PENDING, BigDecimal.valueOf(250), CREATED_AT.plusMinutes(15), List.of());
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(strategyFactory.getStrategy(BookingType.SCHEDULED)).thenReturn(strategy);
        when(strategy.prepareBookingPlan(request, maid)).thenReturn(bookingPlan);
        when(bookingPlanRepository.save(bookingPlan)).thenReturn(savedBookingPlan);
        when(bookingMapper.toBookMaidResponse(savedBookingPlan)).thenReturn(response);

        BookingResponse result = bookingService.bookMaid(request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void holdsTheSlotsForTheConfiguredTime() {
        Maid maid = maidOffering(ServiceType.CLEANING);
        BookingPlan bookingPlan = newBookingPlan();
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(strategyFactory.getStrategy(BookingType.SCHEDULED)).thenReturn(strategy);
        when(strategy.prepareBookingPlan(request, maid)).thenReturn(bookingPlan);

        bookingService.bookMaid(request);

        assertThat(bookingPlan.getHoldExpiresAt()).isEqualTo(CREATED_AT.plusMinutes(15));
    }

    @Test
    void locksTheMaidBeforeBookingAndUnlocksAfter() {
        Maid maid = maidOffering(ServiceType.CLEANING);
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(strategyFactory.getStrategy(BookingType.SCHEDULED)).thenReturn(strategy);
        when(strategy.prepareBookingPlan(request, maid)).thenReturn(newBookingPlan());

        bookingService.bookMaid(request);

        InOrder order = inOrder(lockProvider, transactionTemplate, bookingPlanRepository);
        order.verify(lockProvider).lock(LOCK_KEY);
        order.verify(transactionTemplate).execute(any());
        order.verify(bookingPlanRepository).save(any());
        order.verify(lockProvider).unlock(LOCK_KEY);
    }

    @Test
    void failsWhenMaidDoesNotExistAndStillUnlocks() {
        when(maidRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.bookMaid(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("maid 1 not found");
        verify(lockProvider).unlock(LOCK_KEY);
        verifyNoInteractions(bookingPlanRepository);
    }

    @Test
    void failsWhenMaidDoesNotOfferTheServiceAndStillUnlocks() {
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maidOffering(ServiceType.COOKING)));

        assertThatThrownBy(() -> bookingService.bookMaid(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("maid 1 does not offer CLEANING");
        verify(lockProvider).unlock(LOCK_KEY);
        verifyNoInteractions(strategyFactory, bookingPlanRepository);
    }

    @Test
    void doesNothingWhenLockIsBusy() {
        doThrow(new LockBusyException("maid:1 is busy, please try again")).when(lockProvider).lock(LOCK_KEY);

        assertThatThrownBy(() -> bookingService.bookMaid(request))
                .isInstanceOf(LockBusyException.class)
                .hasMessage("maid:1 is busy, please try again");
        verifyNoInteractions(transactionTemplate, maidRepository, bookingPlanRepository);
    }

    private BookingPlan newBookingPlan() {
        BookingPlan bookingPlan = new BookingPlan();
        bookingPlan.setCreatedAt(CREATED_AT);
        return bookingPlan;
    }

    private Maid maidOffering(ServiceType serviceType) {
        Maid maid = new Maid();
        maid.setId(1L);
        maid.setServiceTypes(Set.of(serviceType));
        return maid;
    }
}
