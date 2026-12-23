package com.cityinfoaggregator.weatherservice.dto;

import java.time.Instant;

public record ForecastHourDto(
        Instant t,
        double temp
) {
}
