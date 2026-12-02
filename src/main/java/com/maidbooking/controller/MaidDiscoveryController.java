package com.maidbooking.controller;

import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.model.response.SearchMaidsResponse;
import com.maidbooking.service.discovery.MaidDiscoveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/maids")
public class MaidDiscoveryController {

    private final MaidDiscoveryService maidDiscoveryService;

    @GetMapping("/search")
    public List<SearchMaidsResponse> searchMaids(@Valid @ParameterObject SearchMaidsRequest request) {
        return maidDiscoveryService.searchMaids(request);
    }
}
