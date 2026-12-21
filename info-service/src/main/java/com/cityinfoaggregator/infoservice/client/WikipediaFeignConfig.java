package com.cityinfoaggregator.infoservice.client;

import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class WikipediaFeignConfig {

    @Bean
    Retryer retryer() {
        return new Retryer.Default(1000, 3000, 3);
    }

    @Bean
    ErrorDecoder errorDecoder() {
        return new RetryableErrorDecoder("Wikipedia");
    }

    @Bean
    RequestInterceptor userAgent() {
        return t -> t.header("User-Agent", "city-info-aggregator");
    }
}
