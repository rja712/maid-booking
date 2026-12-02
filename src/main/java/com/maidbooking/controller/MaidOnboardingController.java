package com.maidbooking.controller;

import com.maidbooking.model.request.CreateMaidRequest;
import com.maidbooking.model.response.CreateMaidResponse;
import com.maidbooking.service.onboarding.MaidOnboardingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/maids")
public class MaidOnboardingController {

    private final MaidOnboardingService maidOnboardingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateMaidResponse createMaid(@Valid @RequestBody CreateMaidRequest request) {
        return maidOnboardingService.createMaid(request);
    }
}
