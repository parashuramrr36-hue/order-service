package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ReservationItemDto(
        UUID productId,
        String sku,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}