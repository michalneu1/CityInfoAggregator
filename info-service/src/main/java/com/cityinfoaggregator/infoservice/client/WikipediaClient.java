package com.cityinfoaggregator.infoservice.client;

import com.cityinfoaggregator.infoservice.dto.WikipediaResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

@FeignClient(value = "wikipedia", configuration = WikipediaFeignConfig.class)
public interface WikipediaClient {

    @GetMapping("/w/api.php?action=query&format=json&formatversion=2&generator=geosearch"
            + "&ggsradius=10000&exintro=1&explaintext=1&exsentences=2"
            + "&piprop=thumbnail&pithumbsize=400&inprop=url")
    WikipediaResponse getNearbyPages(URI baseUrl,
                                     @RequestParam("ggscoord") String coordinates,
                                     @RequestParam("ggslimit") int limit,
                                     @RequestParam("prop") String properties);
}
