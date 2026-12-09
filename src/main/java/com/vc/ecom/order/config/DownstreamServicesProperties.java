package com.vc.ecom.order.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties(prefix = "services")
public record DownstreamServicesProperties(

        @Valid
        @NotNull
        Endpoint customer,

        @Valid
        @NotNull
        Endpoint inventory

) {

    public record Endpoint(

            @NotBlank
            String baseUrl,

            @NotNull
            Duration connectTimeout,

            @NotNull
            Duration readTimeout

    ) {
    }
}