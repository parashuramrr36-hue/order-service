package com.vc.ecom.order.client.dto;

import java.util.UUID;

public record ReservationItemRequest(
        UUID productId,
        Integer quantity
) {
}