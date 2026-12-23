package com.cityinfoaggregator.gatewayservice.dto;

import java.util.List;

public record InfoResponseDto(
        List<InfoDto> info,
        FxDto fx
) {
}
