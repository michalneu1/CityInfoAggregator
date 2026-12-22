package com.cityinfoaggregator.weatherservice;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(
        baseUrlProperties = "spring.cloud.openfeign.client.config.meteo.url"))
class WeatherServiceIntegrationTest {

    private static final String WEATHER = """
            {"current": {"temperature_2m": 18.4, "apparent_temperature": 17.9, "weather_code": 3},
             "hourly": {"time": [1758628800, 1758632400], "temperature_2m": [19.2, 18.7]}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getWeather_openMeteoResponds_returns200WithForecast() throws Exception {
        stubFor(WireMock.get(urlPathEqualTo("/v1/forecast"))
                .withQueryParam("temperature_unit", equalTo("celsius"))
                .willReturn(okJson(WEATHER)));

        mockMvc.perform(get("/internal/weather?lat=50.06&lon=19.94&units=metric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temp").value(18.4))
                .andExpect(jsonPath("$.feelsLike").value(17.9))
                .andExpect(jsonPath("$.condition").value("Cloudy"))
                .andExpect(jsonPath("$.forecastHours.length()").value(2))
                .andExpect(jsonPath("$.forecastHours[0].t").value("2025-09-23T12:00:00Z"))
                .andExpect(jsonPath("$.forecastHours[0].temp").value(19.2))
                .andExpect(jsonPath("$.forecastHours[1].temp").value(18.7))
                .andExpect(jsonPath("$.source").value("Open-Meteo"));
    }

    @Test
    void getWeather_unknownUnits_returns400() throws Exception {
        mockMvc.perform(get("/internal/weather?lat=50.06&lon=19.94&units=kelvin"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWeather_openMeteoFailsTwice_retriesAndReturns200() throws Exception {
        stubFor(WireMock.get(urlPathEqualTo("/v1/forecast"))
                .inScenario("retry").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(429)).willSetStateTo("second"));
        stubFor(WireMock.get(urlPathEqualTo("/v1/forecast"))
                .inScenario("retry").whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(503)).willSetStateTo("ok"));
        stubFor(WireMock.get(urlPathEqualTo("/v1/forecast"))
                .inScenario("retry").whenScenarioStateIs("ok")
                .willReturn(okJson(WEATHER)));

        mockMvc.perform(get("/internal/weather?lat=50.06&lon=19.94"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temp").value(18.4));

        verify(3, getRequestedFor(urlPathEqualTo("/v1/forecast")));
    }
}
