package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;

public class PendingState implements ReservationState {

    @Override
    public ReservationStatus status() {
        return ReservationStatus.PENDING;
    }

    @Override
    public ReservationState confirm() {
        return new ConfirmedState();
    }

    @Override
    public ReservationState cancel() {
        return new CancelledState();
    }

    @Override
    public ReservationState complete() {
        throw new InvalidReservationStateException(
                "No se puede completar una reserva que aun no ha sido confirmada (estado actual: PENDING)");
    }

    @Override
    public ReservationState markPendingPayment() {
        return new PendingPaymentState();
    }
}