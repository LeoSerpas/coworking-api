package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;

public class ConfirmedState implements ReservationState {

    @Override
    public ReservationStatus status() {
        return ReservationStatus.CONFIRMED;
    }

    @Override
    public ReservationState confirm() {
        throw new InvalidReservationStateException("La reserva ya esta confirmada");
    }

    @Override
    public ReservationState cancel() {
        return new CancelledState();
    }

    @Override
    public ReservationState complete() {
        return new CompletedState();
    }

    @Override
    public ReservationState markPendingPayment() {
        throw new InvalidReservationStateException("La reserva ya esta confirmada, no aplica marcarla en espera de pago");
    }
}