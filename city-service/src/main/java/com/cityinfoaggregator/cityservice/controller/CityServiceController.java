package com.cityinfoaggregator.cityservice.controller;

import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.cityinfoaggregator.cityservice.service.CityNameNormalizer;
import com.cityinfoaggregator.cityservice.service.CityService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CityServiceController {

    private final CityService service;
    private final CityNameNormalizer normalizer;

    @GetMapping("/internal/city")
    public CityServiceDto getCityInfo(
            @RequestParam @NotBlank(message = "query is required") String query) {
        return service.getCityInfo(normalizer.clean(query));
    }
}
