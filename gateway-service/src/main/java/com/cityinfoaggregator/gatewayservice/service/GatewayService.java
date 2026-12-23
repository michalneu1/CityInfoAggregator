package com.cityinfoaggregator.gatewayservice.service;

import com.cityinfoaggregator.gatewayservice.client.CityClient;
import com.cityinfoaggregator.gatewayservice.client.InfoClient;
import com.cityinfoaggregator.gatewayservice.client.WeatherClient;
import com.cityinfoaggregator.gatewayservice.dto.GatewayDto;
import com.cityinfoaggregator.gatewayservice.dto.CityDto;
import com.cityinfoaggregator.gatewayservice.dto.FxDto;
import com.cityinfoaggregator.gatewayservice.dto.InfoDto;
import com.cityinfoaggregator.gatewayservice.dto.InfoResponseDto;
import com.cityinfoaggregator.gatewayservice.dto.MetaDto;
import com.cityinfoaggregator.gatewayservice.dto.WeatherDto;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class GatewayService {

    private static final int INFO_LIMIT = 3;

    private final CityClient cityClient;
    private final WeatherClient weatherClient;
    private final InfoClient infoClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    private final ExecutorService executor;

    public GatewayDto getCityInfo(String cityName, String lang, String units) {
        Instant requestedAt = Instant.now();
        log.info("Aggregating city info, city='{}', lang={}, units={}", cityName, lang, units);

        CityDto city = circuitBreakerFactory.create("city")
                .run(() -> cityClient.getCity(cityName), failure -> failCityLookup(cityName, failure));

        CompletableFuture<WeatherDto> weatherFuture = CompletableFuture.supplyAsync(
                () -> circuitBreakerFactory.create("weather")
                        .run(() -> weatherClient.getWeather(city.lat(), city.lon(), units),
                                failure -> fallback("weather-service", failure)),
                executor);

        CompletableFuture<InfoResponseDto> infoFuture = CompletableFuture.supplyAsync(
                () -> circuitBreakerFactory.create("info")
                        .run(() -> infoClient.getInfo(city.lat(), city.lon(), city.country(), lang, INFO_LIMIT),
                                failure -> fallback("info-service", failure)),
                executor);

        WeatherDto weather = weatherFuture.join();
        InfoResponseDto infoResponse = infoFuture.join();

        List<InfoDto> info = infoResponse == null ? null : infoResponse.info();
        FxDto fx = infoResponse == null ? null : infoResponse.fx();
        boolean degraded = weather == null || info == null;

        MetaDto meta = new MetaDto(requestedAt, sources(city, weather, info, fx), degraded);
        log.info("Aggregated city info, city='{}', degraded={}", city.name(), degraded);
        return new GatewayDto(city, weather, info, fx, meta);
    }

    private CityDto failCityLookup(String cityName, Throwable failure) {
        if (failure instanceof FeignException.NotFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "City not found: " + cityName);
        }
        if (failure instanceof FeignException.BadRequest) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid city name: " + cityName);
        }
        log.error("city-service unavailable: {}", failure.toString());
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "City service unavailable");
    }

    private <T> T fallback(String serviceName, Throwable failure) {
        log.warn("{} unavailable, returning partial response: {}", serviceName, failure.toString());
        return null;
    }

    private List<String> sources(CityDto city, WeatherDto weather, List<InfoDto> info, FxDto fx) {
        Stream<String> infoSources = info == null ? Stream.empty() : info.stream().map(InfoDto::source);
        return Stream.concat(
                        Stream.of(city.source(), weather == null ? null : weather.source()),
                        Stream.concat(infoSources, Stream.of(fx == null ? null : fx.source())))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
