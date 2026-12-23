package com.cityinfoaggregator.cityservice.client;

import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class RetryableErrorDecoder implements ErrorDecoder {

    private final String apiName;
    private final ErrorDecoder defaultDecoder = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        Exception exception = defaultDecoder.decode(methodKey, response);
        int status = response.status();
        if (status == 429 || status >= 500) {
            log.warn("{} returned {}, request will be retried ({})", apiName, status, methodKey);
            return new RetryableException(status, exception.getMessage(),
                    response.request().httpMethod(), exception, (Long) null, response.request());
        }
        log.error("{} returned {}, not retrying ({})", apiName, status, methodKey);
        return exception;
    }
}
