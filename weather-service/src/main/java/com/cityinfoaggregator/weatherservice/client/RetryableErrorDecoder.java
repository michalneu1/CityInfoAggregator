package com.cityinfoaggregator.weatherservice.client;

import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class RetryableErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        Exception exception = defaultDecoder.decode(methodKey, response);
        int status = response.status();
        if (status == 429 || status >= 500) {
            log.warn("Open-Meteo returned {}, request will be retried ({})", status, methodKey);
            return new RetryableException(status, exception.getMessage(),
                    response.request().httpMethod(), exception, (Long) null, response.request());
        }
        log.error("Open-Meteo returned {}, not retrying ({})", status, methodKey);
        return exception;
    }
}
