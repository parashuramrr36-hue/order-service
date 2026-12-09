
package com.vc.ecom.order.dto;

import java.time.Instant;

import com.vc.ecom.order.entity.SagaAction;
import com.vc.ecom.order.entity.SagaStep;
import com.vc.ecom.order.entity.SagaStepStatus;

public record SagaStepLogResponse(

        Long id,

        Long orderId,

        SagaStep step,

        SagaAction action,

        SagaStepStatus status,

        String message,

        Instant createdAt

) {
}
