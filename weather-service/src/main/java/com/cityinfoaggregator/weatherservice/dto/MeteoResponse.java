package com.cityinfoaggregator.weatherservice.dto;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record MeteoResponse(
        Current current,
        Hourly hourly
) {
       public record Current(
               @JsonProperty("temperature_2m") Double temperature,
               @JsonProperty("apparent_temperature") Double apparentTemperature,
               @JsonProperty("weather_code") Integer weatherCode) {
       }

       public record Hourly(
               List<Long> time,
               @JsonProperty("temperature_2m") List<Double> temperature) {
       }
}
