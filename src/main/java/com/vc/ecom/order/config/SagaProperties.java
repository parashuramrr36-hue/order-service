
package com.vc.ecom.order.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "saga")
public record SagaProperties(Recovery recovery) {

    public record Recovery(
            long fixedDelayMs,
            Duration stuckAfter) {
    }
}
