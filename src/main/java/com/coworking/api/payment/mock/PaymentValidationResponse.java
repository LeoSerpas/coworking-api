package com.coworking.api.payment.mock;

public record PaymentValidationResponse(
        boolean approved,
        String transactionId,
        String message
) {
}