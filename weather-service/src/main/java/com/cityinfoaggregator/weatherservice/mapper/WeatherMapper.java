package com.cityinfoaggregator.weatherservice.mapper;

import com.cityinfoaggregator.weatherservice.dto.ForecastHourDto;
import com.cityinfoaggregator.weatherservice.dto.MeteoResponse;
import com.cityinfoaggregator.weatherservice.dto.WeatherDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WeatherMapper {

    @Mapping(target = "temp", source = "current.temperature")
    @Mapping(target = "feelsLike", source = "current.apparentTemperature")
    @Mapping(target = "condition", source = "current.weatherCode", qualifiedByName = "wmoToCondition")
    @Mapping(target = "forecastHours", source = "hourly")
    @Mapping(target = "source", constant = "Open-Meteo")
    WeatherDto toDto(MeteoResponse response);

    @Named("wmoToCondition")
    default String wmoToCondition(Integer code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case 0, 1 -> "Clear";
            case 2 -> "Partly cloudy";
            case 3 -> "Cloudy";
            case 45, 48 -> "Fog";
            case 51, 53, 55, 56, 57 -> "Drizzle";
            case 61, 63, 65, 66, 67, 80, 81, 82 -> "Rain";
            case 71, 73, 75, 77, 85, 86 -> "Snow";
            case 95, 96, 97, 99 -> "Thunderstorm";
            default -> "Unknown";
        };
    }

    default List<ForecastHourDto> toForecastHours(MeteoResponse.Hourly hourly) {
        if (hourly == null || hourly.time() == null || hourly.temperature() == null) {
            return List.of();
        }
        int size = Math.min(hourly.time().size(), hourly.temperature().size());
        return IntStream.range(0, size)
                .filter(i -> hourly.time().get(i) != null && hourly.temperature().get(i) != null)
                .mapToObj(i -> new ForecastHourDto(
                        Instant.ofEpochSecond(hourly.time().get(i)),
                        hourly.temperature().get(i)))
                .toList();
    }
}
