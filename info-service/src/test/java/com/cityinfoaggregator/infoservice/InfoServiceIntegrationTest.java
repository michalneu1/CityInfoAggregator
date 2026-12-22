package com.cityinfoaggregator.infoservice;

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
        "info.wikipedia.url-template",
        "spring.cloud.openfeign.client.config.frankfurter.url"}))
class InfoServiceIntegrationTest {

    private static final String PAGES = """
            {"query": {"pages": [
              {"title": "Sukiennice", "extract": "Zabytkowy budynek.", "index": 1,
               "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice"},
              {"title": "Rynek Główny", "extract": "Największy rynek.", "index": 0,
               "fullurl": "https://pl.wikipedia.org/wiki/Rynek", "thumbnail": {"source": "https://img/rynek.jpg"}}
            ]}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getInfo_bothApisRespond_returns200WithSortedInfoAndRates() throws Exception {
        stubFor(WireMock.get(urlPathEqualTo("/w/api.php"))
                .withQueryParam("ggscoord", equalTo("50.06|19.94"))
                .willReturn(okJson(PAGES)));
        stubFor(WireMock.get(urlPathEqualTo("/v1/latest"))
                .withQueryParam("base", equalTo("PLN"))
                .withQueryParam("symbols", equalTo("EUR,USD"))
                .willReturn(okJson("""
                        {"base": "PLN", "rates": {"EUR": 0.23, "USD": 0.25}}
                        """)));

        mockMvc.perform(get("/internal/info?lat=50.06&lon=19.94&country=PL&lang=pl&limit=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.length()").value(2))
                .andExpect(jsonPath("$.info[0].title").value("Rynek Główny"))
                .andExpect(jsonPath("$.info[0].snippet").value("Największy rynek."))
                .andExpect(jsonPath("$.info[0].url").value("https://pl.wikipedia.org/wiki/Rynek"))
                .andExpect(jsonPath("$.info[0].imageUrl").value("https://img/rynek.jpg"))
                .andExpect(jsonPath("$.info[0].source").value("Wikipedia"))
                .andExpect(jsonPath("$.info[1].title").value("Sukiennice"))
                .andExpect(jsonPath("$.fx.localCurrency").value("PLN"))
                .andExpect(jsonPath("$.fx.rates.EUR").value(0.23))
                .andExpect(jsonPath("$.fx.rates.USD").value(0.25))
                .andExpect(jsonPath("$.fx.source").value("Frankfurter"));
    }

    @Test
    void getInfo_limitTooHigh_returns400() throws Exception {
        mockMvc.perform(get("/internal/info?lat=50.06&lon=19.94&limit=11"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getInfo_wikipediaFailsTwice_retriesAndReturns200() throws Exception {
        stubFor(WireMock.get(urlPathEqualTo("/w/api.php"))
                .inScenario("retry").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(429)).willSetStateTo("second"));
        stubFor(WireMock.get(urlPathEqualTo("/w/api.php"))
                .inScenario("retry").whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(503)).willSetStateTo("ok"));
        stubFor(WireMock.get(urlPathEqualTo("/w/api.php"))
                .inScenario("retry").whenScenarioStateIs("ok")
                .willReturn(okJson(PAGES)));

        mockMvc.perform(get("/internal/info?lat=50.06&lon=19.94"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.length()").value(2));

        verify(3, getRequestedFor(urlPathEqualTo("/w/api.php")));
    }
}
