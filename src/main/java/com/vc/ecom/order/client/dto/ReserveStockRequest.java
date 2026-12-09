package com.vc.ecom.order.client.dto;

import java.util.List;

public record ReserveStockRequest(
        Long orderId,
        List<ReservationItemRequest> items
) {
}