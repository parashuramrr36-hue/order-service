package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;

public record ReservationItemDto(
        Long productId,
        String sku,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}