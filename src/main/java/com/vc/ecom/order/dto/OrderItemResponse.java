package com.vc.ecom.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(

        Long id,

        UUID productId,

        String sku,

        String productName,

        Integer quantity,

        BigDecimal unitPrice,

        BigDecimal lineTotal

) {
}