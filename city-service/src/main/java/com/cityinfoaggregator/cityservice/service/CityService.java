package com.cityinfoaggregator.cityservice.service;

import com.cityinfoaggregator.cityservice.client.NominatimClient;
import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.cityinfoaggregator.cityservice.mapper.CityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;


@Slf4j
@Service
@RequiredArgsConstructor
public class CityService {
    private final NominatimClient client;
    private final CityMapper mapper;

    @Cacheable(cacheNames = "cities", key = "#query.toLowerCase()")
    public CityServiceDto getCityInfo(String query) {
        log.info("Looking up city, query='{}'", query);
        CityServiceDto city = client.search(query).stream()
                .findFirst()
                .map(mapper::toDto)
                .orElseThrow(() -> {
                    log.warn("City not found, query='{}'", query);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "City not found: " + query);
                });
        log.info("City found, query='{}', name='{}', country={}", query, city.name(), city.country());
        return city;
    }
}
