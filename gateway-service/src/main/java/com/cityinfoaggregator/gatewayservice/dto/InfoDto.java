package com.cityinfoaggregator.gatewayservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record InfoDto(
        String title,
        String snippet,
        String url,
        String imageUrl,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String source
) {
}
