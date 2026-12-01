package com.maidbooking.controller;

import com.maidbooking.model.request.AddMaidRequest;
import com.maidbooking.model.response.MaidResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maids")
public class MaidOnboardingController {

    @PostMapping
    public MaidResponse addMaid(@RequestBody AddMaidRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
