package com.cityinfoaggregator.cityservice.client;

import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class NominatimFeignConfig {

    @Bean
    Retryer retryer() {
        return new Retryer.Default(1000, 3000, 3);
    }

    @Bean
    ErrorDecoder errorDecoder() {
        return new RetryableErrorDecoder("Nominatim");
    }
}
