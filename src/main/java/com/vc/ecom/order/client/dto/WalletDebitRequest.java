package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;

public record WalletDebitRequest(
        Long orderId,
        BigDecimal amount
) {
}