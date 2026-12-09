
package com.vc.ecom.order.saga;

import org.springframework.http.HttpStatus;

import com.vc.ecom.order.client.RemoteServiceException;
import com.vc.ecom.order.exception.ApiException;
import com.vc.ecom.order.exception.ErrorCode;

public record SagaFailure(
        HttpStatus status,
        String errorCode,
        String message) {

    static SagaFailure from(RuntimeException ex) {

        if (ex instanceof RemoteServiceException remote) {

            if (remote.isClientError()) {
                return new SagaFailure(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        remote.getErrorCode(),
                        remote.getMessage());
            }

            ErrorCode code = remote.isUnavailable()
                    ? ErrorCode.DOWNSTREAM_UNAVAILABLE
                    : ErrorCode.DOWNSTREAM_ERROR;

            return new SagaFailure(
                    code.getStatus(),
                    code.name(),
                    remote.getMessage());
        }

        if (ex instanceof ApiException api) {
            return new SagaFailure(
                    api.getStatus(),
                    api.getErrorCode(),
                    api.getMessage());
        }

        return new SagaFailure(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_ERROR.name(),
                "Unexpected error: " + ex.getMessage());
    }

    String reason() {
        String reason = "[" + errorCode + "] " + message;

        return reason.length() <= 500
                ? reason
                : reason.substring(0, 500);
    }
}
