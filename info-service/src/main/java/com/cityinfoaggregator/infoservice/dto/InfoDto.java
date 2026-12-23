package com.cityinfoaggregator.infoservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record InfoDto(
        String title,
        String snippet,
        String url,
        String imageUrl,
        String source
) {
}
