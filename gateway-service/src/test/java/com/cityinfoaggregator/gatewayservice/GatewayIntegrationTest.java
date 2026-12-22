package com.cityinfoaggregator.gatewayservice;

import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {
        "spring.cloud.openfeign.client.config.city.url",
        "spring.cloud.openfeign.client.config.weather.url",
        "spring.cloud.openfeign.client.config.info.url"}))
class GatewayIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getInfo_allServicesRespond_returns200WithFullAggregate() throws Exception {
        stubCity();
        stubWeather();
        stubInfo();

        mockMvc.perform(get("/api/cities/Krakow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city.name").value("Kraków"))
                .andExpect(jsonPath("$.city.country").value("PL"))
                .andExpect(jsonPath("$.city.lat").value(50.06))
                .andExpect(jsonPath("$.city.lon").value(19.94))
                .andExpect(jsonPath("$.city.source").doesNotExist())
                .andExpect(jsonPath("$.weather.temp").value(18.4))
                .andExpect(jsonPath("$.weather.forecastHours.length()").value(1))
                .andExpect(jsonPath("$.info.length()").value(1))
                .andExpect(jsonPath("$.info[0].title").value("Rynek Główny"))
                .andExpect(jsonPath("$.fx.localCurrency").value("PLN"))
                .andExpect(jsonPath("$.fx.rates.EUR").value(0.23))
                .andExpect(jsonPath("$.fx.rates.USD").value(0.25))
                .andExpect(jsonPath("$.meta.degraded").value(false))
                .andExpect(jsonPath("$.meta.sources",
                        contains("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter")));
    }

    @Test
    void getInfo_weatherServiceFails_returns206WithoutWeather() throws Exception {
        stubCity();
        stubStatus("/internal/weather", 503);
        stubInfo();

        mockMvc.perform(get("/api/cities/Krakow"))
                .andExpect(status().isPartialContent())
                .andExpect(jsonPath("$.weather").doesNotExist())
                .andExpect(jsonPath("$.info.length()").value(1))
                .andExpect(jsonPath("$.meta.degraded").value(true))
                .andExpect(jsonPath("$.meta.sources", contains("Nominatim", "Wikipedia", "Frankfurter")));
    }

    @Test
    void getInfo_infoServiceFails_returns206WithoutInfoAndFx() throws Exception {
        stubCity();
        stubWeather();
        stubStatus("/internal/info", 503);

        mockMvc.perform(get("/api/cities/Krakow"))
                .andExpect(status().isPartialContent())
                .andExpect(jsonPath("$.weather.temp").value(18.4))
                .andExpect(jsonPath("$.info").doesNotExist())
                .andExpect(jsonPath("$.fx").doesNotExist())
                .andExpect(jsonPath("$.meta.degraded").value(true))
                .andExpect(jsonPath("$.meta.sources", contains("Nominatim", "Open-Meteo")));
    }

    @Test
    void getInfo_cityNotFound_returns404() throws Exception {
        stubStatus("/internal/city", 404);

        mockMvc.perform(get("/api/cities/Qwertyzzz"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("City not found: Qwertyzzz"));
    }

    @Test
    void getInfo_cityServiceFails_returns503() throws Exception {
        stubStatus("/internal/city", 503);

        mockMvc.perform(get("/api/cities/Krakow"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("City service unavailable"));
    }

    @Test
    void getInfo_unknownUnits_returns400() throws Exception {
        mockMvc.perform(get("/api/cities/Krakow").param("units", "kelvin"))
                .andExpect(status().isBadRequest());
    }

    private void stubCity() {
        stubFor(WireMock.get(urlPathEqualTo("/internal/city"))
                .withQueryParam("query", equalTo("Krakow"))
                .willReturn(okJson("""
                        {"name": "Kraków", "country": "PL", "lat": 50.06, "lon": 19.94, "source": "Nominatim"}
                        """)));
    }

    private void stubWeather() {
        stubFor(WireMock.get(urlPathEqualTo("/internal/weather"))
                .withQueryParam("units", equalTo("metric"))
                .willReturn(okJson("""
                        {"temp": 18.4, "feelsLike": 17.9, "condition": "Cloudy",
                         "forecastHours": [{"t": "2025-09-23T12:00:00Z", "temp": 19.2}], "source": "Open-Meteo"}
                        """)));
    }

    private void stubInfo() {
        stubFor(WireMock.get(urlPathEqualTo("/internal/info"))
                .withQueryParam("country", equalTo("PL"))
                .withQueryParam("lang", equalTo("pl"))
                .willReturn(okJson("""
                        {"info": [{"title": "Rynek Główny", "snippet": "Największy rynek.",
                                   "url": "https://pl.wikipedia.org/wiki/Rynek", "source": "Wikipedia"}],
                         "fx": {"localCurrency": "PLN", "rates": {"EUR": 0.23, "USD": 0.25}, "source": "Frankfurter"}}
                        """)));
    }

    private void stubStatus(String path, int status) {
        stubFor(WireMock.get(urlPathEqualTo(path))
                .willReturn(aResponse().withStatus(status)));
    }
}
