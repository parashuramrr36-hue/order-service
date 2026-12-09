package com.vc.ecom.order.saga;

import com.vc.ecom.order.entity.SagaStep;

/**
 * A compensation registered for a step;
 * run in reverse order if the saga fails.
 */
public record CompensatingAction(
        SagaStep step,
        Runnable action
) {
}