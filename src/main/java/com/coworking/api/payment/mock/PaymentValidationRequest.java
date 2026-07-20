package com.coworking.api.payment.mock;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentValidationRequest(
        @NotNull Long reservationId,
        @NotNull @Positive BigDecimal amount
) {
}