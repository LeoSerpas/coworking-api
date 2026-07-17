package com.coworking.api.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Formato uniforme para TODAS las respuestas de error de la API.
 * Es un record (Java 16+): clase inmutable de solo datos, sin necesidad
 * de escribir getters/constructor a mano.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {
}