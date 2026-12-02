package com.maidbooking.service.booking;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.exception.LockBusyException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.mapper.BookingPlanMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.enums.BookingStatus;
import com.maidbooking.model.enums.BookingType;
import com.maidbooking.model.enums.ServiceType;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.BookingPlanResponse;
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

    @Mock
    private MaidRepository maidRepository;

    @Mock
    private BookingPlanRepository bookingPlanRepository;

    @Mock
    private BookingStrategyFactory strategyFactory;

    @Mock
    private BookingPlanMapper bookingPlanMapper;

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
        BookingPlan bookingPlan = new BookingPlan();
        BookingPlan savedBookingPlan = new BookingPlan();
        BookingPlanResponse response = new BookingPlanResponse(10L, "customer-1", 1L, ServiceType.CLEANING, BookingType.SCHEDULED, BookingStatus.PENDING_PAYMENT, List.of());
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(strategyFactory.strategyFor(BookingType.SCHEDULED)).thenReturn(strategy);
        when(strategy.createBookingPlan(request, maid)).thenReturn(bookingPlan);
        when(bookingPlanRepository.save(bookingPlan)).thenReturn(savedBookingPlan);
        when(bookingPlanMapper.toResponse(savedBookingPlan)).thenReturn(response);

        BookingPlanResponse result = bookingService.bookMaid(request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void locksTheMaidBeforeBookingAndUnlocksAfter() {
        Maid maid = maidOffering(ServiceType.CLEANING);
        when(maidRepository.findById(1L)).thenReturn(Optional.of(maid));
        when(strategyFactory.strategyFor(BookingType.SCHEDULED)).thenReturn(strategy);
        when(strategy.createBookingPlan(request, maid)).thenReturn(new BookingPlan());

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

    private Maid maidOffering(ServiceType serviceType) {
        Maid maid = new Maid();
        maid.setId(1L);
        maid.setServiceTypes(Set.of(serviceType));
        return maid;
    }
}
