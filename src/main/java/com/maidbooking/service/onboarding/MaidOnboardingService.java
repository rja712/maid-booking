package com.maidbooking.service.onboarding;

import com.maidbooking.exception.ConflictException;
import com.maidbooking.mapper.MaidMapper;
import com.maidbooking.model.entity.Maid;
import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.response.AddMaidResponse;
import com.maidbooking.repository.MaidRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MaidOnboardingService {

    private final MaidRepository maidRepository;
    private final MaidMapper maidMapper;

    public AddMaidResponse addMaid(AddMaidRequest request) {

        if (maidRepository.existsByGovernmentId(request.governmentId())) {
            throw new ConflictException("a maid with this governmentId is already onboarded");
        }

        Maid maid = maidRepository.save(maidMapper.toEntity(request));
        return maidMapper.toAddMaidResponse(maid);
    }
}
