package com.coworking.api.exception;

/**
 * Se lanza cuando se intenta crear una reserva que se solapa con otra
 * reserva activa (no cancelada) ya existente para el mismo espacio.
 * El GlobalExceptionHandler la traduce a HTTP 409 (Conflict).
 */
public class OverlappingReservationException extends RuntimeException {

    public OverlappingReservationException(String message) {
        super(message);
    }
}