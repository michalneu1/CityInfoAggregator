package com.cityinfoaggregator.gatewayservice;

import com.cityinfoaggregator.gatewayservice.dto.GatewayDto;
import com.cityinfoaggregator.gatewayservice.dto.CityDto;
import com.cityinfoaggregator.gatewayservice.dto.FxDto;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.city.url", wireMock::baseUrl);
        registry.add("spring.cloud.openfeign.client.config.weather.url", wireMock::baseUrl);
        registry.add("spring.cloud.openfeign.client.config.info.url", wireMock::baseUrl);
    }

    @Test
    void returnsFullAggregate() {
        wireMock.stubFor(get(urlPathEqualTo("/internal/city"))
                .withQueryParam("query", equalTo("Krakow"))
                .willReturn(okJson("""
                        {"name": "Kraków", "country": "PL", "lat": 50.06, "lon": 19.94, "source": "Nominatim"}
                        """)));
        wireMock.stubFor(get(urlPathEqualTo("/internal/weather"))
                .withQueryParam("units", equalTo("metric"))
                .willReturn(okJson("""
                        {"temp": 18.4, "feelsLike": 17.9, "condition": "Cloudy",
                         "forecastHours": [{"t": "2025-09-23T12:00:00Z", "temp": 19.2}], "source": "Open-Meteo"}
                        """)));
        wireMock.stubFor(get(urlPathEqualTo("/internal/info"))
                .withQueryParam("country", equalTo("PL"))
                .withQueryParam("lang", equalTo("pl"))
                .willReturn(okJson("""
                        {"info": [{"title": "Rynek Główny", "snippet": "Największy rynek.",
                                   "url": "https://pl.wikipedia.org/wiki/Rynek", "source": "Wikipedia"}],
                         "fx": {"localCurrency": "PLN", "rates": {"EUR": 0.23, "USD": 0.25}, "source": "Frankfurter"}}
                        """)));

        ResponseEntity<GatewayDto> response = RestClient.create("http://localhost:" + port).get()
                .uri("/api/cities/Krakow")
                .retrieve()
                .toEntity(GatewayDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        GatewayDto body = response.getBody();
        assertThat(body.city()).isEqualTo(new CityDto("Kraków", "PL", 50.06, 19.94, null));
        assertThat(body.weather().temp()).isEqualTo(18.4);
        assertThat(body.weather().forecastHours()).hasSize(1);
        assertThat(body.info()).singleElement()
                .satisfies(info -> assertThat(info.title()).isEqualTo("Rynek Główny"));
        assertThat(body.fx()).isEqualTo(new FxDto("PLN", Map.of("EUR", 0.23, "USD", 0.25), "Frankfurter"));
        assertThat(body.meta().degraded()).isFalse();
        assertThat(body.meta().sources()).containsExactly("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter");
    }
}
