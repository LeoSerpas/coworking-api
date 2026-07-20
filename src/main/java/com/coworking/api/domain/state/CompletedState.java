package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;

/**
 * Estado terminal: ninguna transicion es valida desde aqui.
 */
public class CompletedState implements ReservationState {

    @Override
    public ReservationStatus status() {
        return ReservationStatus.COMPLETED;
    }

    @Override
    public ReservationState confirm() {
        throw new InvalidReservationStateException("No se puede confirmar una reserva ya completada");
    }

    @Override
    public ReservationState cancel() {
        throw new InvalidReservationStateException("No se puede cancelar una reserva ya completada");
    }

    @Override
    public ReservationState complete() {
        throw new InvalidReservationStateException("La reserva ya esta completada");
    }

    @Override
    public ReservationState markPendingPayment() {
        throw new InvalidReservationStateException("No se puede marcar en espera de pago una reserva ya completada");
    }
}