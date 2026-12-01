package com.maidbooking.controller;

import com.maidbooking.model.request.SearchMaidsRequest;
import com.maidbooking.model.response.MaidResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/maids")
public class MaidDiscoveryController {

    @GetMapping("/search")
    public List<MaidResponse> searchMaids(SearchMaidsRequest request) {
        throw new UnsupportedOperationException("TODO");
    }
}
