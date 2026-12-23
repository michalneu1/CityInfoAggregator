package com.cityinfoaggregator.infoservice.service;

import com.cityinfoaggregator.infoservice.client.FrankfurterClient;
import com.cityinfoaggregator.infoservice.client.WikipediaClient;
import com.cityinfoaggregator.infoservice.dto.FxDto;
import com.cityinfoaggregator.infoservice.dto.InfoDto;
import com.cityinfoaggregator.infoservice.dto.InfoResponseDto;
import com.cityinfoaggregator.infoservice.dto.WikipediaResponse;
import com.cityinfoaggregator.infoservice.mapper.InfoMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class InfoService {

    private static final String WIKIPEDIA_PROPERTIES = "extracts|pageimages|info";
    private static final List<String> QUOTE_CURRENCIES = List.of("PLN", "EUR", "USD");

    private final WikipediaClient wikipediaClient;
    private final FrankfurterClient frankfurterClient;
    private final InfoMapper mapper;
    @Value("${info.wikipedia.url-template}")
    private final String wikipediaUrlTemplate;

    // Collects nearby facts and exchange rates for a city
    public InfoResponseDto getInfo(double lat, double lon, String country, String lang, int limit) {
        log.info("Looking up info, lat={}, lon={}, country={}, lang={}, limit={}", lat, lon, country, lang, limit);

        List<InfoDto> info = null;
        FeignException infoFailure = null;
        try {
            info = fetchInfo(lat, lon, lang, limit);
        } catch (FeignException e) {
            infoFailure = e;
            log.warn("Wikipedia lookup failed, returning response without info: {}", e.getMessage());
        }

        FxDto fx = null;
        String currency = toCurrency(country);
        if (currency != null) {
            try {
                fx = fetchFx(currency);
            } catch (FeignException e) {
                log.warn("Exchange rate lookup failed for {}, returning response without fx: {}", currency, e.getMessage());
            }
        }

        if (info == null && fx == null) {
            throw infoFailure;
        }
        return new InfoResponseDto(info, fx);
    }

    // Gets nearby articles from Wikipedia
    private List<InfoDto> fetchInfo(double lat, double lon, String lang, int limit) {
        URI baseUrl = URI.create(wikipediaUrlTemplate.formatted(lang));
        WikipediaResponse response = wikipediaClient.getNearbyPages(baseUrl, lat + "|" + lon, limit, WIKIPEDIA_PROPERTIES);
        if (response == null || response.query() == null || response.query().pages() == null) {
            return List.of();
        }
        return response.query().pages().stream()
                .sorted(Comparator.comparing(WikipediaResponse.Page::index, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(mapper::toInfoDto)
                .toList();
    }

    // Gets exchange rates for the local currency
    private FxDto fetchFx(String currency) {
        String symbols = QUOTE_CURRENCIES.stream()
                .filter(c -> !c.equals(currency))
                .collect(Collectors.joining(","));
        return mapper.toFxDto(frankfurterClient.getRates(currency, symbols));
    }

    // Converts country to currency, e.g. PL to PLN
    private String toCurrency(String country) {
        if (country == null || country.isBlank()) {
            return null;
        }
        try {
            Currency currency = Currency.getInstance(Locale.of("", country.toUpperCase()));
            return currency == null ? null : currency.getCurrencyCode();
        } catch (IllegalArgumentException e) {
            log.warn("Unknown country code '{}', skipping fx", country);
            return null;
        }
    }
}
