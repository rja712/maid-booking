package com.maidbooking.controller;

import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.model.response.ErrorResponse;
import com.maidbooking.model.response.SearchMaidsResponse;
import com.maidbooking.service.discovery.MaidDiscoveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Search", description = "Find maids")
@RequiredArgsConstructor
@RequestMapping("/api/maids")
public class MaidDiscoveryController {

    private final MaidDiscoveryService maidDiscoveryService;

    @Operation(summary = "Search maids", description = "Finds maids who work on the given date. Optional filters: localities, service types (empty means all), rating, price, gender, and a time range in which the maid must be free.")
    @ApiResponse(responseCode = "200", description = "Matching maids. Empty list if none.")
    @ApiResponse(responseCode = "400", description = "Missing or invalid filter", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/search")
    public List<SearchMaidsResponse> searchMaids(@Valid @ParameterObject SearchMaidsRequest request) {
        return maidDiscoveryService.searchMaids(request);
    }
}
