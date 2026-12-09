package com.vc.ecom.order.client;

import org.springframework.web.client.RestClient;

import com.vc.ecom.order.client.dto.*;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryServiceClient {

    private static final String SERVICE = "inventory-service";

    private final RestClient restClient;

    public ReservationDto reserve(ReserveStockRequest request) {
        return RemoteCalls.execute(SERVICE, "reserve", () ->
                restClient.post()
                        .uri("/api/inventory/reservations")
                        .body(request)
                        .retrieve()
                        .body(ReservationDto.class));
    }

    public ReservationDto confirm(Long orderId) {
        return RemoteCalls.execute(SERVICE, "confirm", () ->
                restClient.post()
                        .uri("/api/inventory/reservations/{orderId}/confirm", orderId)
                        .retrieve()
                        .body(ReservationDto.class));
    }

    public void release(Long orderId) {
        RemoteCalls.execute(SERVICE, "release", () ->
                restClient.post()
                        .uri("/api/inventory/reservations/{orderId}/release", orderId)
                        .retrieve()
                        .toBodilessEntity());
    }
}