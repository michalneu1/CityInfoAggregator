package com.cityinfoaggregator.gatewayservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CityDto(
        String name,
        String country,
        double lat,
        double lon,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String source
) {
}
