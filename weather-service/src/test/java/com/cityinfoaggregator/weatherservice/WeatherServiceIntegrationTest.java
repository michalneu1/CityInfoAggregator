package com.cityinfoaggregator.weatherservice;

import com.cityinfoaggregator.weatherservice.dto.ForecastHourDto;
import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WeatherServiceIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.meteo.url", wireMock::baseUrl);
    }

    @Test
    void returnsCurrentWeatherWithForecast() {
        wireMock.stubFor(get(urlPathEqualTo("/v1/forecast"))
                .withQueryParam("temperature_unit", equalTo("celsius"))
                .willReturn(okJson("""
                        {"current": {"temperature_2m": 18.4, "apparent_temperature": 17.9, "weather_code": 3},
                         "hourly": {"time": [1758628800, 1758632400], "temperature_2m": [19.2, 18.7]}}
                        """)));

        WeatherDto weather = RestClient.create("http://localhost:" + port).get()
                .uri("/internal/weather?lat=50.06&lon=19.94&units=metric")
                .retrieve()
                .body(WeatherDto.class);

        assertThat(weather).isEqualTo(new WeatherDto(18.4, 17.9, "Cloudy",
                List.of(new ForecastHourDto(Instant.ofEpochSecond(1758628800), 19.2),
                        new ForecastHourDto(Instant.ofEpochSecond(1758632400), 18.7)),
                "Open-Meteo"));
    }
}
