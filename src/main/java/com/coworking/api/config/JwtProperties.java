package com.coworking.api.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Agrupa toda la configuracion de JWT bajo el prefijo "security.jwt" del
 * application.yml, en vez de usar @Value("${...}") disperso en varias
 * clases (que es justo lo que el PDF pide evitar).
 *
 * @Validated hace que Spring valide estos valores AL ARRANCAR la app:
 * si falta el secret-key o el tiempo de expiracion es invalido, la app
 * no arranca (fail-fast) en vez de fallar despues, a medio uso, con un
 * error confuso.
 */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(

        @NotBlank(message = "security.jwt.secret-key es obligatorio")
        String secretKey,

        @Positive(message = "security.jwt.expiration-minutes debe ser mayor a 0")
        long expirationMinutes
) {
}