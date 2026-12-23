package com.cityinfoaggregator.cityservice.client;

import com.cityinfoaggregator.cityservice.dto.NominatimResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(value="nominatim", configuration=NominatimFeignConfig.class)
public interface NominatimClient {

    @GetMapping("/search?format=json&limit=1&addressdetails=1&featureType=settlement")
    List<NominatimResponse> search(@RequestParam("q") String query);
}
