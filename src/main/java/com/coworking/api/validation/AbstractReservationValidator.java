package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;

/**
 * Clase base que maneja el mecanismo generico de la cadena (guardar el
 * "siguiente" y delegarle despues de validar). Las subclases solo
 * implementan SU propia regla en doValidate(), sin preocuparse de como
 * se conecta con el resto de la cadena.
 */
public abstract class AbstractReservationValidator implements ReservationValidator {

    private ReservationValidator next;

    @Override
    public void setNext(ReservationValidator next) {
        this.next = next;
    }

    @Override
    public void validate(Reservation reservation) {
        doValidate(reservation);
        if (next != null) {
            next.validate(reservation);
        }
    }

    protected abstract void doValidate(Reservation reservation);
}