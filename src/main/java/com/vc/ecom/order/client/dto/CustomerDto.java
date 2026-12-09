package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CustomerDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String status,
        BigDecimal walletBalance,
        Instant createdAt,
        Instant updatedAt
) {

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }
}