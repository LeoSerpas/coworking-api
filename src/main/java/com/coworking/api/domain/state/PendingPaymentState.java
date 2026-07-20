package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;

/**
 * Se llega aqui cuando la validacion de pago no pudo completarse (ver
 * PaymentGatewayClient - Circuit Breaker abierto o el proveedor fallo).
 * A diferencia de CANCELLED/COMPLETED, NO es un estado terminal: se
 * puede reintentar confirmar (si el pago se valida exitosamente la
 * proxima vez) o cancelar (si el usuario se rinde de esperar).
 */
public class PendingPaymentState implements ReservationState {

    @Override
    public ReservationStatus status() {
        return ReservationStatus.PENDING_PAYMENT;
    }

    @Override
    public ReservationState confirm() {
        // Reintento exitoso: el pago si se pudo validar esta vez.
        return new ConfirmedState();
    }

    @Override
    public ReservationState cancel() {
        return new CancelledState();
    }

    @Override
    public ReservationState complete() {
        throw new InvalidReservationStateException(
                "No se puede completar una reserva que nunca llego a confirmarse (esta en espera de pago)");
    }

    @Override
    public ReservationState markPendingPayment() {
        // Idempotente: si el reintento de pago vuelve a fallar, se
        // queda en el mismo estado, no es un error.
        return this;
    }
}