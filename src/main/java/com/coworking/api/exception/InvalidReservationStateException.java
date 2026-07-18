package com.coworking.api.exception;

/**
 * Se lanza cuando se intenta una transicion de estado invalida sobre una
 * reserva (ej. cancelar algo ya cancelado). El GlobalExceptionHandler la
 * traduce a HTTP 409 (Conflict) - mismo codigo que usamos para recursos
 * duplicados, porque conceptualmente es el mismo tipo de problema: la
 * operacion es valida en si misma, pero choca con el estado actual del
 * recurso.
 */
public class InvalidReservationStateException extends RuntimeException {

    public InvalidReservationStateException(String message) {
        super(message);
    }
}