
package com.vc.ecom.order.client.dto;

import java.math.BigDecimal;

public record WalletRefundRequest(

        BigDecimal amount,

        String referenceId

) {

}
