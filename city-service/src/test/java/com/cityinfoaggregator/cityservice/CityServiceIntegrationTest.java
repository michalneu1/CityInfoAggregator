package com.cityinfoaggregator.cityservice;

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
@EnableWireMock(@ConfigureWireMock(baseUrlProperties = {
        "spring.cloud.openfeign.client.config.nominatim.url",
        "spring.cloud.openfeign.client.config.photon.url"}))
class CityServiceIntegrationTest {

    private static final String KRAKOW = """
            [{"name": "Kraków", "lat": "50.0619474", "lon": "19.9368564", "address": {"country_code": "pl"}}]
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getCityInfo_cityFoundInNominatim_returns200WithCity() throws Exception {
        stubNominatim("krakow", KRAKOW);

        mockMvc.perform(get("/internal/city").param("query", "krakow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"))
                .andExpect(jsonPath("$.country").value("PL"))
                .andExpect(jsonPath("$.lat").value(50.0619474))
                .andExpect(jsonPath("$.lon").value(19.9368564))
                .andExpect(jsonPath("$.source").value("Nominatim"));
    }

    @Test
    void getCityInfo_sameCityTwice_callsNominatimOnce() throws Exception {
        stubNominatim("Cracow", KRAKOW);

        mockMvc.perform(get("/internal/city").param("query", "Cracow")).andExpect(status().isOk());
        mockMvc.perform(get("/internal/city").param("query", "CRACOW")).andExpect(status().isOk());

        verify(1, getRequestedFor(urlPathEqualTo("/search")));
    }

    @Test
    void getCityInfo_typoAndExtraSpaces_returns200WithCityFromPhoton() throws Exception {
        stubNominatim("Krakkow", "[]");
        stubPhoton("krakkow");

        mockMvc.perform(get("/internal/city").param("query", "  Krakkow "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"))
                .andExpect(jsonPath("$.lat").value(50.0619474))
                .andExpect(jsonPath("$.lon").value(19.9368564))
                .andExpect(jsonPath("$.source").value("Photon"));
    }

    @Test
    void getCityInfo_noSimilarCity_returns404() throws Exception {
        stubNominatim("Niemcy", "[]");
        stubPhoton("niemcy");

        mockMvc.perform(get("/internal/city").param("query", "Niemcy"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("City not found: Niemcy"));
    }

    @Test
    void getCityInfo_blankQuery_returns400() throws Exception {
        mockMvc.perform(get("/internal/city").param("query", " "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getCityInfo_nominatimFailsTwice_retriesAndReturns200() throws Exception {
        stubFor(WireMock.get(urlPathEqualTo("/search"))
                .inScenario("retry").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(429)).willSetStateTo("second"));
        stubFor(WireMock.get(urlPathEqualTo("/search"))
                .inScenario("retry").whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(503)).willSetStateTo("ok"));
        stubFor(WireMock.get(urlPathEqualTo("/search"))
                .inScenario("retry").whenScenarioStateIs("ok")
                .willReturn(okJson(KRAKOW)));

        mockMvc.perform(get("/internal/city").param("query", "retry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kraków"));

        verify(3, getRequestedFor(urlPathEqualTo("/search")));
    }

    private void stubNominatim(String query, String body) {
        stubFor(WireMock.get(urlPathEqualTo("/search"))
                .withQueryParam("q", equalTo(query))
                .willReturn(okJson(body)));
    }

    private void stubPhoton(String query) {
        stubFor(WireMock.get(urlPathEqualTo("/api"))
                .withQueryParam("q", equalTo(query))
                .willReturn(okJson("""
                        {"features": [
                          {"properties": {"name": "Krackow", "countrycode": "DE"},
                           "geometry": {"coordinates": [14.2641713, 53.3429873]}},
                          {"properties": {"name": "Kraków", "countrycode": "PL"},
                           "geometry": {"coordinates": [19.9368564, 50.0619474]}}]}
                        """)));
    }
}
