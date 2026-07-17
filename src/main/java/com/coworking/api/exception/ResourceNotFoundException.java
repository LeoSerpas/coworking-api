package com.coworking.api.exception;

/**
 * Se lanza cuando se busca un recurso (usuario, espacio, reserva...) por
 * su id y no existe. El GlobalExceptionHandler la traduce a HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}