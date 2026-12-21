package com.cityinfoaggregator.gatewayservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GatewayDto(
        CityDto city,
        WeatherDto weather,
        List<InfoDto> info,
        FxDto fx,
        MetaDto meta
) {
}
