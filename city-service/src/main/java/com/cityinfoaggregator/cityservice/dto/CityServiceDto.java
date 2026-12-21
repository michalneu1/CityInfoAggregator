package com.cityinfoaggregator.cityservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CityServiceDto(
        String name,
        String country,
        double lat,
        double lon,
        String source
) {
}
