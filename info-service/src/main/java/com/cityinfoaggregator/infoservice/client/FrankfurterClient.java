package com.cityinfoaggregator.infoservice.client;

import com.cityinfoaggregator.infoservice.dto.FrankfurterResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(value = "frankfurter", configuration = FrankfurterFeignConfig.class)
public interface FrankfurterClient {

    @GetMapping("/v1/latest")
    FrankfurterResponse getRates(@RequestParam("base") String base,
                                 @RequestParam("symbols") String symbols);
}
