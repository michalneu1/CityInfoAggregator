package com.cityinfoaggregator.weatherservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WeatherDto(
        Double temp,
        Double feelsLike,
        String condition,
        List<ForecastHourDto> forecastHours,
        String source
) {
}
