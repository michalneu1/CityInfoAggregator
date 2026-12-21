package com.cityinfoaggregator.weatherservice.client;

import com.cityinfoaggregator.weatherservice.dto.MeteoResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient(value="meteo", configuration=MeteoFeignConfig.class)
public interface MeteoClient {

    @GetMapping("/v1/forecast?current=temperature_2m,apparent_temperature,weather_code"
            + "&hourly=temperature_2m&forecast_hours=24&timeformat=unixtime")
    MeteoResponse getWeather(@RequestParam("latitude") double lat,
                               @RequestParam("longitude") double lon,
                               @RequestParam("temperature_unit") String temperatureUnit);

}
