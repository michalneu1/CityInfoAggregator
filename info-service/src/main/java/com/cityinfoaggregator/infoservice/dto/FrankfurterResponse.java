package com.cityinfoaggregator.infoservice.dto;

import java.util.Map;

public record FrankfurterResponse(
        String base,
        Map<String, Double> rates) {
}
