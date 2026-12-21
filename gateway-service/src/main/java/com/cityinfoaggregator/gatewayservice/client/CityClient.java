package com.cityinfoaggregator.gatewayservice.client;

import com.cityinfoaggregator.gatewayservice.dto.CityDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient("city")
public interface CityClient {

    @GetMapping("/internal/city")
    CityDto getCity(@RequestParam("query") String query);
}
