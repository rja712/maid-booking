package com.maidbooking.service.booking;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.factory.LockProvider;
import com.maidbooking.lock.factory.LockProviderFactory;
import com.maidbooking.mapper.BookingMapper;
import com.maidbooking.model.entity.BookingPlan;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.BookingResponse;
import com.maidbooking.repository.BookingPlanRepository;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.service.booking.factory.BookingStrategyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final MaidRepository maidRepository;
    private final BookingPlanRepository bookingPlanRepository;
    private final BookingStrategyFactory strategyFactory;
    private final BookingMapper bookingMapper;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    public BookingResponse bookMaid(BookMaidRequest request) {

        String lockKey = "maid:" + request.maidId();
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> createBookingPlan(request));
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    private BookingResponse createBookingPlan(BookMaidRequest request) {

        Maid maid = maidRepository.findWithLockById(request.maidId())
                .orElseThrow(() -> new NotFoundException("maid " + request.maidId() + " not found"));

        if (!maid.getServiceTypes().contains(request.serviceType())) {
            throw new InvalidRequestException("maid " + maid.getId() + " does not offer " + request.serviceType());
        }

        BookingPlan bookingPlan = strategyFactory
                .getStrategy(request.bookingType())
                .prepareBookingPlan(request, maid);

        return bookingMapper.toBookMaidResponse(bookingPlanRepository.save(bookingPlan));
    }
}
