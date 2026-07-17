package com.coworking.api.exception;

/**
 * Se lanza cuando se intenta crear un recurso que viola una restriccion
 * de unicidad de negocio (ej. username o email ya registrado).
 * El GlobalExceptionHandler la traduce a HTTP 409 (Conflict).
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}