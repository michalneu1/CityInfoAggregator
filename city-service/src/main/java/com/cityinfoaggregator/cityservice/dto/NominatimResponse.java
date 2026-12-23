package com.cityinfoaggregator.cityservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NominatimResponse(
        String name,
        double lat,
        double lon,
        Address address) {
    public record Address(@JsonProperty("country_code") String countryCode) {
    }
}
