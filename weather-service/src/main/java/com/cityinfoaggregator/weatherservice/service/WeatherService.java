package com.cityinfoaggregator.weatherservice.service;

import com.cityinfoaggregator.weatherservice.client.MeteoClient;
import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import com.cityinfoaggregator.weatherservice.mapper.WeatherMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {
    private final MeteoClient client;
    private final WeatherMapper mapper;

    public WeatherDto getWeather(double lat, double lon, String units) {
        log.info("Looking up weather, lat={}, lon={}, units={}", lat, lon, units);
        String temperatureUnit = "imperial".equals(units) ? "fahrenheit" : "celsius";
        WeatherDto weather = mapper.toDto(client.getWeather(lat, lon, temperatureUnit));
        log.info("Weather found, lat={}, lon={}, temp={}, condition={}", lat, lon, weather.temp(), weather.condition());
        return weather;
    }
}
