package com.cityinfoaggregator.gatewayservice.controller;

import com.cityinfoaggregator.gatewayservice.dto.GatewayDto;
import com.cityinfoaggregator.gatewayservice.service.GatewayService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GatewayController {

    private final GatewayService service;

    @GetMapping("/api/cities/{city}")
    public ResponseEntity<GatewayDto> getInfo(
            @PathVariable
            @NotBlank(message = "city is required")
            @Size(max = 100, message = "city must be at most 100 characters long")
            String city,
            @RequestParam(defaultValue = "pl")
            @Pattern(regexp = "[a-z]{2,3}", message = "lang must be a 2-3 letter lowercase code")
            String lang,
            @RequestParam(defaultValue = "metric")
            @Pattern(regexp = "metric|imperial", message = "units must be metric or imperial")
            String units) {
        GatewayDto result = service.getCityInfo(city.trim(), lang, units);
        HttpStatus status = result.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        return ResponseEntity.status(status).body(result);
    }
}
