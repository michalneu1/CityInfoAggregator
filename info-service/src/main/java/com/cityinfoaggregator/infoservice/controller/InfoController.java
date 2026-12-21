package com.cityinfoaggregator.infoservice.controller;

import com.cityinfoaggregator.infoservice.dto.InfoResponseDto;
import com.cityinfoaggregator.infoservice.service.InfoService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InfoController {

    private final InfoService service;

    @GetMapping("/internal/info")
    public InfoResponseDto getInfo(
            @RequestParam
            @DecimalMin(value = "-90", message = "lat must be at least -90")
            @DecimalMax(value = "90", message = "lat must be at most 90")
            double lat,
            @RequestParam
            @DecimalMin(value = "-180", message = "lon must be at least -180")
            @DecimalMax(value = "180", message = "lon must be at most 180")
            double lon,
            @RequestParam(required = false)
            @Pattern(regexp = "[A-Za-z]{2}", message = "country must be a 2-letter code")
            String country,
            @RequestParam(defaultValue = "pl")
            @Pattern(regexp = "[a-z]{2,3}", message = "lang must be a 2-3 letter lowercase code")
            String lang,
            @RequestParam(defaultValue = "3")
            @Min(value = 1, message = "limit must be at least 1")
            @Max(value = 10, message = "limit must be at most 10")
            int limit) {
        return service.getInfo(lat, lon, country, lang, limit);
    }
}
