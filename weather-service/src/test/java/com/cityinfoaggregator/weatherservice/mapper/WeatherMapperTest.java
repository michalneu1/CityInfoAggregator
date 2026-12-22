package com.cityinfoaggregator.weatherservice.mapper;

import com.cityinfoaggregator.weatherservice.dto.ForecastHourDto;
import com.cityinfoaggregator.weatherservice.dto.MeteoResponse;
import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherMapperTest {

    private final WeatherMapper mapper = Mappers.getMapper(WeatherMapper.class);

    @Test
    void toDto_fullResponse_returnsWeatherWithForecast() {
        MeteoResponse response = new MeteoResponse(
                new MeteoResponse.Current(21.5, 20.1, 61),
                new MeteoResponse.Hourly(List.of(1758628800L), List.of(22.0)));

        WeatherDto weather = mapper.toDto(response);

        assertThat(weather).isEqualTo(new WeatherDto(21.5, 20.1, "Rain",
                List.of(new ForecastHourDto(Instant.ofEpochSecond(1758628800), 22.0)),
                "Open-Meteo"));
    }
}
