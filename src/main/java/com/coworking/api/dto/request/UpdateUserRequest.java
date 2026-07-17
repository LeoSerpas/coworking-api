package com.coworking.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO para actualizar los datos basicos de un usuario (nombre y email).
 * No incluye password ni role a proposito: cambiar la contrasena y
 * cambiar el rol son operaciones mas sensibles que conviene modelar
 * aparte (endpoints propios), en vez de permitirlas dentro de un PUT
 * generico donde podrian pasar desapercibidas.
 */
public record UpdateUserRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150)
        String name,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato valido")
        String email
) {
}