package com.cityinfoaggregator.cityservice.service;

import com.cityinfoaggregator.cityservice.client.NominatimClient;
import com.cityinfoaggregator.cityservice.client.PhotonClient;
import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.cityinfoaggregator.cityservice.mapper.CityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CityService {
    private static final double MIN_SIMILARITY = 0.93;

    private final NominatimClient nominatimClient;
    private final PhotonClient photonClient;
    private final CityNameNormalizer normalizer;
    private final CityMapper mapper;

    @Cacheable(cacheNames = "cities", key = "#query.toLowerCase()")
    public CityServiceDto getCityInfo(String query) {
        log.info("Looking up city, query='{}'", query);
        CityServiceDto city = nominatimClient.search(query).stream()
                .findFirst()
                .map(mapper::toDto)
                .or(() -> findSimilar(query))
                .orElseThrow(() -> {
                    log.warn("City not found, query='{}'", query);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "City not found: " + query);
                });
        log.info("City found, query='{}', name='{}', country={}", query, city.name(), city.country());
        return city;
    }

    private Optional<CityServiceDto> findSimilar(String query) {
        log.info("No exact match, trying fuzzy search, query='{}'", query);
        return photonClient.search(normalizer.transliterate(query)).features().stream()
                .map(mapper::toDto)
                .filter(city -> city.name() != null)
                .filter(city -> normalizer.similarity(query, city.name()) >= MIN_SIMILARITY)
                .max(Comparator.comparingDouble(city -> normalizer.similarity(query, city.name())));
    }
}
