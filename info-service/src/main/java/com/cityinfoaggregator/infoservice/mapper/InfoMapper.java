package com.cityinfoaggregator.infoservice.mapper;

import com.cityinfoaggregator.infoservice.dto.FrankfurterResponse;
import com.cityinfoaggregator.infoservice.dto.FxDto;
import com.cityinfoaggregator.infoservice.dto.InfoDto;
import com.cityinfoaggregator.infoservice.dto.WikipediaResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface InfoMapper {

    @Mapping(target = "snippet", source = "extract")
    @Mapping(target = "url", source = "fullurl")
    @Mapping(target = "imageUrl", source = "thumbnail.source")
    @Mapping(target = "source", constant = "Wikipedia")
    InfoDto toInfoDto(WikipediaResponse.Page page);

    @Mapping(target = "localCurrency", source = "base")
    @Mapping(target = "source", constant = "Frankfurter")
    FxDto toFxDto(FrankfurterResponse response);

    default String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
