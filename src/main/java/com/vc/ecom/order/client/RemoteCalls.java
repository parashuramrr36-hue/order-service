package com.vc.ecom.order.client;

import java.util.function.Supplier;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import com.vc.ecom.order.client.dto.RemoteApiError;

final class RemoteCalls {

    private RemoteCalls() {
    }

    static <T> T execute(String service, String operation, Supplier<T> call) {
        try {
            return call.get();

        } catch (RestClientResponseException ex) {

            RemoteApiError error = readError(ex);

            String code = error != null && error.errorCode() != null
                    ? error.errorCode()
                    : ex.getStatusCode().is4xxClientError()
                            ? "DOWNSTREAM_REJECTED"
                            : "DOWNSTREAM_ERROR";

            String message = error != null && error.message() != null
                    ? error.message()
                    : ex.getStatusText();

            throw new RemoteServiceException(
                    service,
                    operation,
                    ex.getStatusCode().value(),
                    code,
                    message);

        } catch (ResourceAccessException ex) {

            throw new RemoteServiceException(
                    service,
                    operation,
                    0,
                    "DOWNSTREAM_UNAVAILABLE",
                    "Service unreachable: " + ex.getMessage());
        }
    }

    private static RemoteApiError readError(RestClientResponseException ex) {
        try {
            return ex.getResponseBodyAs(RemoteApiError.class);
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}