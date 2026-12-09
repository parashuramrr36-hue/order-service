
package com.vc.ecom.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.vc.ecom.order.entity.OrderStatus;

public record OrderResponse(

        Long id,

        Long customerId,

        OrderStatus status,

        BigDecimal totalAmount,

        String failureReason,

        List<OrderItemResponse> items,

        Instant createdAt,

        Instant updatedAt

) {
}
