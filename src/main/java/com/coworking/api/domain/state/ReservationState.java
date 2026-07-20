package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;

/**
 * Patron State (GoF). Cada implementacion conoce UNICAMENTE las
 * transiciones validas desde su propio estado. El metodo que no aplica
 * (ej. cancelar algo ya cancelado) lanza InvalidReservationStateException
 * en vez de fallar silenciosamente o dejar la decision a un if/switch
 * externo disperso por el servicio.
 */
public interface ReservationState {

    ReservationStatus status();

    ReservationState confirm();

    ReservationState cancel();

    ReservationState complete();

    /**
     * Transicion usada cuando la validacion de pago no se puede
     * completar (circuito del Circuit Breaker abierto, o el proveedor
     * de pago fallo) - en vez de fallar la peticion completa, la
     * reserva queda en PENDING_PAYMENT para reintentar mas tarde.
     */
    ReservationState markPendingPayment();
}