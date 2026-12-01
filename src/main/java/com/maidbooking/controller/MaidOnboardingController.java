package com.maidbooking.controller;

import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.response.MaidResponse;
import com.maidbooking.service.onboarding.MaidOnboardingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/maids")
public class MaidOnboardingController {

    private final MaidOnboardingService maidOnboardingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MaidResponse addMaid(@Valid @RequestBody AddMaidRequest request) {
        return maidOnboardingService.addMaid(request);
    }
}
