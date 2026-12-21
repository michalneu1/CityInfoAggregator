package com.cityinfoaggregator.infoservice;

import com.cityinfoaggregator.infoservice.dto.FxDto;
import com.cityinfoaggregator.infoservice.dto.InfoDto;
import com.cityinfoaggregator.infoservice.dto.InfoResponseDto;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InfoServiceIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("info.wikipedia.url-template", wireMock::baseUrl);
        registry.add("spring.cloud.openfeign.client.config.frankfurter.url", wireMock::baseUrl);
    }

    @Test
    void returnsInfoAndExchangeRates() {
        wireMock.stubFor(get(urlPathEqualTo("/w/api.php"))
                .withQueryParam("ggscoord", equalTo("50.06|19.94"))
                .willReturn(okJson("""
                        {"query": {"pages": [
                          {"title": "Sukiennice", "extract": "Zabytkowy budynek.", "index": 1,
                           "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice"},
                          {"title": "Rynek Główny", "extract": "Największy rynek.", "index": 0,
                           "fullurl": "https://pl.wikipedia.org/wiki/Rynek", "thumbnail": {"source": "https://img/rynek.jpg"}}
                        ]}}
                        """)));
        wireMock.stubFor(get(urlPathEqualTo("/v1/latest"))
                .withQueryParam("base", equalTo("PLN"))
                .withQueryParam("symbols", equalTo("EUR,USD"))
                .willReturn(okJson("""
                        {"base": "PLN", "rates": {"EUR": 0.23, "USD": 0.25}}
                        """)));

        InfoResponseDto response = RestClient.create("http://localhost:" + port).get()
                .uri("/internal/info?lat=50.06&lon=19.94&country=PL&lang=pl&limit=3")
                .retrieve()
                .body(InfoResponseDto.class);

        assertThat(response).isEqualTo(new InfoResponseDto(
                List.of(new InfoDto("Rynek Główny", "Największy rynek.", "https://pl.wikipedia.org/wiki/Rynek",
                                "https://img/rynek.jpg", "Wikipedia"),
                        new InfoDto("Sukiennice", "Zabytkowy budynek.", "https://pl.wikipedia.org/wiki/Sukiennice",
                                null, "Wikipedia")),
                new FxDto("PLN", Map.of("EUR", 0.23, "USD", 0.25), "Frankfurter")));
    }
}
