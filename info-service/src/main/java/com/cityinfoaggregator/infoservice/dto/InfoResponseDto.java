package com.cityinfoaggregator.infoservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record InfoResponseDto(
        List<InfoDto> info,
        FxDto fx
) {
}
