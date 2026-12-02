package com.maidbooking.controller;

import com.maidbooking.model.request.CreateMaidRequest;
import com.maidbooking.model.response.CreateMaidResponse;
import com.maidbooking.model.response.ErrorResponse;
import com.maidbooking.service.onboarding.MaidOnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Maids", description = "Add a maid")
@RequiredArgsConstructor
@RequestMapping("/api/maids")
public class MaidOnboardingController {

    private final MaidOnboardingService maidOnboardingService;

    @Operation(summary = "Add a maid", description = "Onboards a maid with services, price per hour and weekly working hours.")
    @ApiResponse(responseCode = "201", description = "Maid added. Returns the maid id.")
    @ApiResponse(responseCode = "400", description = "Missing or invalid field, bad Aadhaar number or overlapping working hours", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "A maid with this governmentId already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateMaidResponse createMaid(@Valid @RequestBody CreateMaidRequest request) {
        return maidOnboardingService.createMaid(request);
    }
}
