
package com.vc.ecom.order.client;

import java.util.UUID;

import org.springframework.web.client.RestClient;

import com.vc.ecom.order.client.dto.InventoryProductDto;
import com.vc.ecom.order.client.dto.ReservationItemRequest;
import com.vc.ecom.order.client.dto.StockReservationResponse;

public class InventoryServiceClient {

    private static final String SERVICE = "inventory-service";

    private final RestClient restClient;

    public InventoryServiceClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public InventoryProductDto getProduct(UUID productId) {

        return RemoteCalls.execute(SERVICE, "getProduct", () ->
                restClient.get()
                        .uri("/api/inventory/products/{id}", productId)
                        .retrieve()
                        .body(InventoryProductDto.class));
    }

    public StockReservationResponse reserve(ReservationItemRequest request) {

        return RemoteCalls.execute(SERVICE, "reserve", () ->
                restClient.post()
                        .uri("/api/inventory/products/reserve")
                        .body(request)
                        .retrieve()
                        .body(StockReservationResponse.class));
    }

    public StockReservationResponse confirm(ReservationItemRequest request) {

        return RemoteCalls.execute(SERVICE, "confirm", () ->
                restClient.post()
                        .uri("/api/inventory/products/confirm")
                        .body(request)
                        .retrieve()
                        .body(StockReservationResponse.class));
    }

    public StockReservationResponse release(ReservationItemRequest request) {

        return RemoteCalls.execute(SERVICE, "release", () ->
                restClient.post()
                        .uri("/api/inventory/products/release")
                        .body(request)
                        .retrieve()
                        .body(StockReservationResponse.class));
    }
}
