package com.cityinfoaggregator.cityservice.mapper;

import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.cityinfoaggregator.cityservice.dto.NominatimResponse;
import com.cityinfoaggregator.cityservice.dto.PhotonResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;


@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CityMapper {

    @Mapping(target = "country", source = "address.countryCode", qualifiedByName = "upper")
    @Mapping(target = "source", constant = "Nominatim")
    CityServiceDto toDto(NominatimResponse response);

    @Mapping(target = "name", source = "properties.name")
    @Mapping(target = "country", source = "properties.countryCode", qualifiedByName = "upper")
    @Mapping(target = "lat", expression = "java(feature.geometry().coordinates().get(1))")
    @Mapping(target = "lon", expression = "java(feature.geometry().coordinates().get(0))")
    @Mapping(target = "source", constant = "Photon")
    CityServiceDto toDto(PhotonResponse.Feature feature);

    @Named("upper")
    default String upper(String code) {
        return (code == null || code.isBlank()) ? null : code.toUpperCase();
    }

    default String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
