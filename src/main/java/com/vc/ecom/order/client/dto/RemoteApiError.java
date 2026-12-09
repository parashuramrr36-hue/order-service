package com.vc.ecom.order.client.dto;

public record RemoteApiError(
        String errorCode,
        String message
) {
}