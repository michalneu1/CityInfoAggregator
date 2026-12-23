package com.cityinfoaggregator.weatherservice.service;

import com.cityinfoaggregator.weatherservice.client.MeteoClient;
import com.cityinfoaggregator.weatherservice.dto.MeteoResponse;
import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import com.cityinfoaggregator.weatherservice.mapper.WeatherMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeatherServiceTest {

    @Mock
    private MeteoClient client;

    private WeatherService service;

    @BeforeEach
    void setUp() {
        service = new WeatherService(client, Mappers.getMapper(WeatherMapper.class));
    }

    @ParameterizedTest
    @CsvSource({"metric,celsius", "imperial,fahrenheit"})
    void getWeather_unitsGiven_asksForMatchingTemperatureUnit(String units, String temperatureUnit) {
        when(client.getWeather(50.06, 19.94, temperatureUnit)).thenReturn(
                new MeteoResponse(new MeteoResponse.Current(18.4, 17.9, 3), null));

        WeatherDto result = service.getWeather(50.06, 19.94, units);

        assertThat(result).isEqualTo(new WeatherDto(18.4, 17.9, "Cloudy", List.of(), "Open-Meteo"));
    }
}
