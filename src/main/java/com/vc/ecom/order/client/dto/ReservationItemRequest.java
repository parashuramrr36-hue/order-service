package com.vc.ecom.order.client.dto;

public record ReservationItemRequest(
        Long productId,
        Integer quantity
) {
}