package com.cityinfoaggregator.gatewayservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WeatherDto(
        Double temp,
        Double feelsLike,
        String condition,
        List<ForecastHourDto> forecastHours,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String source
) {
}
