package com.cityinfoaggregator.infoservice.service;

import com.cityinfoaggregator.infoservice.client.FrankfurterClient;
import com.cityinfoaggregator.infoservice.client.WikipediaClient;
import com.cityinfoaggregator.infoservice.dto.FrankfurterResponse;
import com.cityinfoaggregator.infoservice.dto.FxDto;
import com.cityinfoaggregator.infoservice.dto.InfoDto;
import com.cityinfoaggregator.infoservice.dto.InfoResponseDto;
import com.cityinfoaggregator.infoservice.dto.WikipediaResponse;
import com.cityinfoaggregator.infoservice.mapper.InfoMapper;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InfoServiceTest {

    private static final URI WIKIPEDIA_URL = URI.create("https://pl.wikipedia.org");
    private static final InfoDto SUKIENNICE = new InfoDto("Sukiennice", "Zabytkowy budynek.",
            "https://pl.wikipedia.org/wiki/Sukiennice", null, "Wikipedia");
    private static final FxDto PLN_RATES = new FxDto("PLN", Map.of("EUR", 0.23, "USD", 0.25), "Frankfurter");

    @Mock
    private WikipediaClient wikipediaClient;
    @Mock
    private FrankfurterClient frankfurterClient;

    private InfoService service;

    @BeforeEach
    void setUp() {
        service = new InfoService(wikipediaClient, frankfurterClient,
                Mappers.getMapper(InfoMapper.class), "https://%s.wikipedia.org");
    }

    @Test
    void getInfo_bothApisRespond_returnsInfoAndRates() {
        when(wikipediaClient.getNearbyPages(eq(WIKIPEDIA_URL), eq("50.06|19.94"), eq(3), anyString()))
                .thenReturn(wikipediaResponse());
        when(frankfurterClient.getRates("PLN", "EUR,USD")).thenReturn(frankfurterResponse());

        InfoResponseDto result = service.getInfo(50.06, 19.94, "PL", "pl", 3);

        assertThat(result).isEqualTo(new InfoResponseDto(List.of(SUKIENNICE), PLN_RATES));
    }

    @Test
    void getInfo_wikipediaFails_returnsRatesOnly() {
        FeignException failure = mock(FeignException.class);
        when(wikipediaClient.getNearbyPages(eq(WIKIPEDIA_URL), eq("50.06|19.94"), eq(3), anyString()))
                .thenThrow(failure);
        when(frankfurterClient.getRates("PLN", "EUR,USD")).thenReturn(frankfurterResponse());

        InfoResponseDto result = service.getInfo(50.06, 19.94, "PL", "pl", 3);

        assertThat(result).isEqualTo(new InfoResponseDto(null, PLN_RATES));
    }

    @Test
    void getInfo_frankfurterFails_returnsInfoOnly() {
        FeignException failure = mock(FeignException.class);
        when(wikipediaClient.getNearbyPages(eq(WIKIPEDIA_URL), eq("50.06|19.94"), eq(3), anyString()))
                .thenReturn(wikipediaResponse());
        when(frankfurterClient.getRates("PLN", "EUR,USD")).thenThrow(failure);

        InfoResponseDto result = service.getInfo(50.06, 19.94, "PL", "pl", 3);

        assertThat(result).isEqualTo(new InfoResponseDto(List.of(SUKIENNICE), null));
    }

    @Test
    void getInfo_bothApisFail_throwsWikipediaException() {
        FeignException wikipediaFailure = mock(FeignException.class);
        FeignException frankfurterFailure = mock(FeignException.class);
        when(wikipediaClient.getNearbyPages(eq(WIKIPEDIA_URL), eq("50.06|19.94"), eq(3), anyString()))
                .thenThrow(wikipediaFailure);
        when(frankfurterClient.getRates("PLN", "EUR,USD")).thenThrow(frankfurterFailure);

        assertThatThrownBy(() -> service.getInfo(50.06, 19.94, "PL", "pl", 3)).isSameAs(wikipediaFailure);
    }

    @Test
    void getInfo_countryMissing_returnsInfoWithoutCallingFrankfurter() {
        when(wikipediaClient.getNearbyPages(eq(WIKIPEDIA_URL), eq("50.06|19.94"), eq(3), anyString()))
                .thenReturn(wikipediaResponse());

        InfoResponseDto result = service.getInfo(50.06, 19.94, null, "pl", 3);

        assertThat(result).isEqualTo(new InfoResponseDto(List.of(SUKIENNICE), null));
        verifyNoInteractions(frankfurterClient);
    }

    private WikipediaResponse wikipediaResponse() {
        return new WikipediaResponse(new WikipediaResponse.Query(List.of(
                new WikipediaResponse.Page("Sukiennice", "Zabytkowy budynek.",
                        "https://pl.wikipedia.org/wiki/Sukiennice", 0, null))));
    }

    private FrankfurterResponse frankfurterResponse() {
        return new FrankfurterResponse("PLN", Map.of("EUR", 0.23, "USD", 0.25));
    }
}
