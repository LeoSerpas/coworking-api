package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;

/**
 * Estado terminal: ninguna transicion es valida desde aqui.
 */
public class CancelledState implements ReservationState {

    @Override
    public ReservationStatus status() {
        return ReservationStatus.CANCELLED;
    }

    @Override
    public ReservationState confirm() {
        throw new InvalidReservationStateException("No se puede confirmar una reserva cancelada");
    }

    @Override
    public ReservationState cancel() {
        throw new InvalidReservationStateException("La reserva ya esta cancelada");
    }

    @Override
    public ReservationState complete() {
        throw new InvalidReservationStateException("No se puede completar una reserva cancelada");
    }

    @Override
    public ReservationState markPendingPayment() {
        throw new InvalidReservationStateException("No se puede marcar en espera de pago una reserva cancelada");
    }
}