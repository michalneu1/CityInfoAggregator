package com.cityinfoaggregator.cityservice;

import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CityServiceIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.nominatim.url", wireMock::baseUrl);
    }

    @Test
    void returnsNormalizedCity() {
        wireMock.stubFor(get(urlPathEqualTo("/search"))
                .withQueryParam("q", equalTo("krakow"))
                .willReturn(okJson("""
                        [{"name": "Kraków", "lat": "50.0619474", "lon": "19.9368564",
                          "address": {"country_code": "pl"}}]
                        """)));

        CityServiceDto city = RestClient.create("http://localhost:" + port).get()
                .uri("/internal/city?query=krakow")
                .retrieve()
                .body(CityServiceDto.class);

        assertThat(city).isEqualTo(new CityServiceDto("Kraków", "PL", 50.0619474, 19.9368564, "Nominatim"));
    }
}
