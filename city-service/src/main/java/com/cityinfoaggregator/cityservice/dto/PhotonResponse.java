package com.cityinfoaggregator.cityservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PhotonResponse(List<Feature> features) {

    public record Feature(Properties properties, Geometry geometry) {
    }

    public record Properties(String name, @JsonProperty("countrycode") String countryCode) {
    }

    public record Geometry(List<Double> coordinates) {
    }
}
