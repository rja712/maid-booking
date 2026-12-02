package com.maidbooking.service.booking;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.exception.NotFoundException;
import com.maidbooking.lock.LockProvider;
import com.maidbooking.lock.LockProviderFactory;
import com.maidbooking.mapper.PlanMapper;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.entity.Plan;
import com.maidbooking.model.request.BookMaidRequest;
import com.maidbooking.model.response.PlanResponse;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.repository.PlanRepository;
import com.maidbooking.service.booking.strategy.BookingStrategyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final MaidRepository maidRepository;
    private final PlanRepository planRepository;
    private final BookingStrategyFactory strategyFactory;
    private final PlanMapper planMapper;
    private final LockProviderFactory lockProviderFactory;
    private final TransactionTemplate transactionTemplate;

    public PlanResponse bookMaid(BookMaidRequest request) {

        String lockKey = "maid:" + request.maidId();
        LockProvider lockProvider = lockProviderFactory.lockProvider();

        lockProvider.lock(lockKey);
        try {
            return transactionTemplate.execute(status -> createPlan(request));
        } finally {
            lockProvider.unlock(lockKey);
        }
    }

    private PlanResponse createPlan(BookMaidRequest request) {

        Maid maid = maidRepository.findById(request.maidId())
                .orElseThrow(() -> new NotFoundException("maid " + request.maidId() + " not found"));

        if (!maid.getServiceTypes().contains(request.serviceType())) {
            throw new InvalidRequestException("maid " + maid.getId() + " does not offer " + request.serviceType());
        }

        Plan plan = strategyFactory
                .strategyFor(request.bookingType())
                .createPlan(request, maid);

        return planMapper.toResponse(planRepository.save(plan));
    }
}
