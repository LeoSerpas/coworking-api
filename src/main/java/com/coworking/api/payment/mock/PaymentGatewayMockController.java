package com.coworking.api.payment.mock;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * SIMULACION de un proveedor de pagos externo. NO es un endpoint de
 * negocio real - existe unicamente para que PaymentGatewayClient (Parte
 * B) tenga algo inestable a lo que llamar, y asi poder demostrar el
 * Circuit Breaker con un comportamiento realista: aprobaciones rapidas
 * la mayoria de las veces, lentitud ocasional, y fallos ocasionales -
 * tal como pide el enunciado ("servicio externo simulado...
 * potencialmente inestable/lento").
 *
 * Probabilidades (deliberadamente agresivas para poder disparar el
 * circuito facilmente al probar, ver README):
 * - 50% aprueba rapido
 * - 20% se tarda 4-7 segundos (dispara el timeout del Circuit Breaker)
 * - 30% falla directamente (500)
 */
@RestController
@RequestMapping("/internal/payment-gateway")
@Tag(name = "Payment Gateway (simulacion)",
        description = "Simula un proveedor de pagos externo inestable - NO es parte de la API de negocio real")
public class PaymentGatewayMockController {

    @Operation(summary = "Validar un pago (simulado, comportamiento aleatorio)")
    @PostMapping("/validate")
    public ResponseEntity<PaymentValidationResponse> validate(@Valid @RequestBody PaymentValidationRequest request)
            throws InterruptedException {

        int roll = ThreadLocalRandom.current().nextInt(100);

        if (roll < 50) {
            return ResponseEntity.ok(approved());
        } else if (roll < 70) {
            Thread.sleep(ThreadLocalRandom.current().nextLong(4000, 7000));
            return ResponseEntity.ok(approved());
        } else {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulacion: el proveedor de pagos no respondio correctamente");
        }
    }

    private PaymentValidationResponse approved() {
        return new PaymentValidationResponse(true, UUID.randomUUID().toString(), "Pago aprobado");
    }
}