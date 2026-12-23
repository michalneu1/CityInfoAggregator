package com.cityinfoaggregator.cityservice.client;

import com.cityinfoaggregator.cityservice.dto.PhotonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(value="photon", configuration=PhotonFeignConfig.class)
public interface PhotonClient {

    @GetMapping("/api?limit=5&layer=city")
    PhotonResponse search(@RequestParam("q") String query);
}
