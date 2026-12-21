package com.cityinfoaggregator.weatherservice.controller;

import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import com.cityinfoaggregator.weatherservice.service.WeatherService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WeatherController {
    final private WeatherService service;

    @GetMapping("/internal/weather")
    public WeatherDto getWeather(
            @RequestParam
            @DecimalMin(value = "-90", message = "lat must be at least -90")
            @DecimalMax(value = "90", message = "lat must be at most 90")
            double lat,
            @RequestParam
            @DecimalMin(value = "-180", message = "lon must be at least -180")
            @DecimalMax(value = "180", message = "lon must be at most 180")
            double lon,
            @RequestParam(defaultValue = "metric")
            @Pattern(regexp = "metric|imperial", message = "units must be metric or imperial")
            String units) {
        return service.getWeather(lat, lon, units);
    }
}
