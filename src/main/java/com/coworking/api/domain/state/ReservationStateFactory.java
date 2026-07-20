package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;

/**
 * Unico lugar del codigo que "traduce" el enum guardado en base de datos
 * al objeto de estado correspondiente. Este switch NO es la logica de
 * transiciones que el patron State evita (eso vive dentro de cada
 * clase de estado) - es solo una fabrica de objetos, equivalente a un
 * "new" seleccionado segun el tipo.
 */
public final class ReservationStateFactory {

    private ReservationStateFactory() {
    }

    public static ReservationState from(ReservationStatus status) {
        return switch (status) {
            case PENDING -> new PendingState();
            case PENDING_PAYMENT -> new PendingPaymentState();
            case CONFIRMED -> new ConfirmedState();
            case CANCELLED -> new CancelledState();
            case COMPLETED -> new CompletedState();
        };
    }
}