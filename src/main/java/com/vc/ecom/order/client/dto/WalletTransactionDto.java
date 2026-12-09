package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;

public record WalletTransactionDto(
        Long id,
        Long customerId,
        Long orderId,
        String type,
        BigDecimal amount,
        BigDecimal balanceAfter
) {
}