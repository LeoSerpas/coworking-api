package com.coworking.api.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "payment.gateway")
public record PaymentGatewayProperties(

        @NotBlank(message = "payment.gateway.base-url es obligatorio")
        String baseUrl
) {
}