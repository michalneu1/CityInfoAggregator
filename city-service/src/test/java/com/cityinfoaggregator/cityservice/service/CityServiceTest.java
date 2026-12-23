package com.cityinfoaggregator.cityservice.service;

import com.cityinfoaggregator.cityservice.client.NominatimClient;
import com.cityinfoaggregator.cityservice.client.PhotonClient;
import com.cityinfoaggregator.cityservice.dto.CityServiceDto;
import com.cityinfoaggregator.cityservice.dto.NominatimResponse;
import com.cityinfoaggregator.cityservice.dto.PhotonResponse;
import com.cityinfoaggregator.cityservice.mapper.CityMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CityServiceTest {

    @Mock
    private NominatimClient nominatimClient;
    @Mock
    private PhotonClient photonClient;

    private CityService service;

    @BeforeEach
    void setUp() {
        service = new CityService(nominatimClient, photonClient, new CityNameNormalizer(),
                Mappers.getMapper(CityMapper.class));
    }

    @Test
    void getCityInfo_cityFoundInNominatim_returnsCityWithoutCallingPhoton() {
        when(nominatimClient.search("Krakow")).thenReturn(List.of(
                new NominatimResponse("Kraków", 50.06, 19.94, new NominatimResponse.Address("pl"))));

        CityServiceDto result = service.getCityInfo("Krakow");

        assertThat(result).isEqualTo(new CityServiceDto("Kraków", "PL", 50.06, 19.94, "Nominatim"));
        verifyNoInteractions(photonClient);
    }

    @Test
    void getCityInfo_typoInName_returnsMostSimilarCityFromPhoton() {
        when(nominatimClient.search("Krakkow")).thenReturn(List.of());
        when(photonClient.search("krakkow")).thenReturn(new PhotonResponse(List.of(
                feature("Krackow", "DE", 53.34, 14.26),
                feature("Kraków", "PL", 50.06, 19.94))));

        CityServiceDto result = service.getCityInfo("Krakkow");

        assertThat(result).isEqualTo(new CityServiceDto("Kraków", "PL", 50.06, 19.94, "Photon"));
    }

    @Test
    void getCityInfo_photonResultNotSimilar_throwsNotFound() {
        when(nominatimClient.search("Niemcy")).thenReturn(List.of());
        when(photonClient.search("niemcy")).thenReturn(new PhotonResponse(List.of(
                feature("Niemcza", "PL", 50.72, 16.84))));

        assertThatThrownBy(() -> service.getCityInfo("Niemcy"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("City not found: Niemcy")
                .extracting("statusCode").isEqualTo(HttpStatus.NOT_FOUND);
    }

    private PhotonResponse.Feature feature(String name, String country, double lat, double lon) {
        return new PhotonResponse.Feature(new PhotonResponse.Properties(name, country),
                new PhotonResponse.Geometry(List.of(lon, lat)));
    }
}
