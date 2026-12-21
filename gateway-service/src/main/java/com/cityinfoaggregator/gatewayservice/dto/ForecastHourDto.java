package com.cityinfoaggregator.gatewayservice.dto;

import java.time.Instant;


public record ForecastHourDto(
        Instant t,
        double temp
) {
}
