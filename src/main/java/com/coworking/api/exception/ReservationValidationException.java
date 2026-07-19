package com.coworking.api.exception;

/**
 * Se lanza cuando una de las validaciones de negocio de la cadena
 * (Chain of Responsibility) antes de confirmar una reserva falla -
 * ej. el espacio ya no esta activo, el usuario fue deshabilitado, o
 * el horario ya paso. Distinta de InvalidReservationStateException
 * (esa es sobre transiciones de estado invalidas, patron State); esta
 * es sobre REGLAS DE NEGOCIO adicionales, no sobre el estado en si.
 * El GlobalExceptionHandler la traduce a HTTP 400.
 */
public class ReservationValidationException extends RuntimeException {

    public ReservationValidationException(String message) {
        super(message);
    }
}