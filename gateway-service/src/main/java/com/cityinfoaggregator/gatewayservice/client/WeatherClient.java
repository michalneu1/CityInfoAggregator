package com.cityinfoaggregator.gatewayservice.client;

import com.cityinfoaggregator.gatewayservice.dto.WeatherDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient("weather")
public interface WeatherClient {

    @GetMapping("/internal/weather")
    WeatherDto getWeather(@RequestParam("lat") double lat,
                          @RequestParam("lon") double lon,
                          @RequestParam("units") String units);
}
