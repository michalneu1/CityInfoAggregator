package com.cityinfoaggregator.gatewayservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FxDto(
        String localCurrency,
        Map<String, Double> rates,
        String source
) {
}
