package com.coworking.api.payment;

import com.coworking.api.payment.mock.PaymentValidationRequest;
import com.coworking.api.payment.mock.PaymentValidationResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * Envuelve la llamada al proveedor de pago (simulado) con un Circuit
 * Breaker. Si el proveedor falla repetidamente (supera el umbral
 * configurado), el circuito se "abre" y las siguientes llamadas ni
 * siquiera intentan la peticion HTTP - van directo al fallback,
 * evitando saturar un servicio que ya sabemos que esta fallando.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentGatewayClient {

    private final RestClient paymentGatewayRestClient;

    @CircuitBreaker(name = "paymentGateway", fallbackMethod = "fallback")
    public PaymentValidationResponse validate(Long reservationId, BigDecimal amount) {
        return paymentGatewayRestClient.post()
                .uri("/internal/payment-gateway/validate")
                .body(new PaymentValidationRequest(reservationId, amount))
                .retrieve()
                .body(PaymentValidationResponse.class);
    }

    /**
     * Metodo de fallback: Resilience4j lo invoca automaticamente por
     * reflexion cuando validate() lanza una excepcion (timeout, error
     * del proveedor) O cuando el circuito esta abierto (ni siquiera se
     * intenta la llamada real). La firma debe coincidir con el metodo
     * original + un ultimo parametro Throwable.
     */
    @SuppressWarnings({"unused", "java:S1172"})
    private PaymentValidationResponse fallback(Long reservationId, BigDecimal amount, Throwable ex) {
        log.warn("Fallback de pago activado para la reserva {} (circuito abierto o llamada fallida): {}",
                reservationId, ex.getMessage());
        return new PaymentValidationResponse(false, null, "Servicio de pago no disponible temporalmente");
    }
}