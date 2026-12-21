package com.cityinfoaggregator.gatewayservice.client;

import com.cityinfoaggregator.gatewayservice.dto.InfoResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient("info")
public interface InfoClient {

    @GetMapping("/internal/info")
    InfoResponseDto getInfo(@RequestParam("lat") double lat,
                            @RequestParam("lon") double lon,
                            @RequestParam(value = "country", required = false) String country,
                            @RequestParam("lang") String lang,
                            @RequestParam("limit") int limit);
}
