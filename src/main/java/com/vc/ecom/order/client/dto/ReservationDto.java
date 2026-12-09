package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReservationDto(
        Long reservationId,
        Long orderId,
        String status,
        List<ReservationItemDto> items,
        BigDecimal totalAmount,
        Instant createdAt
) {
}