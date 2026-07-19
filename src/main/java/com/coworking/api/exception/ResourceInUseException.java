package com.coworking.api.exception;

/**
 * Se lanza al intentar eliminar un recurso que todavia tiene datos
 * dependientes asociados (ej. un espacio o usuario con reservas
 * existentes). El GlobalExceptionHandler la traduce a HTTP 409
 * (Conflict). En estos casos, la alternativa recomendada es desactivar
 * el recurso (borrado logico) en vez de eliminarlo fisicamente.
 */
public class ResourceInUseException extends RuntimeException {

    public ResourceInUseException(String message) {
        super(message);
    }
}