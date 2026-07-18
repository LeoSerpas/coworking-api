package com.coworking.api.dto.request;

import com.coworking.api.domain.SpaceType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Se usa tanto para crear como para actualizar un espacio (mismo shape
 * de datos en ambos casos, a diferencia de UpdateUserRequest que es mas
 * restringido). No incluye "active": activar/desactivar es una
 * operacion aparte (igual que enable/disable en usuarios), no algo que
 * se cambie con un PUT generico.
 */
public record SpaceRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150)
        String name,

        @NotNull(message = "El tipo de espacio es obligatorio")
        SpaceType type,

        @NotNull(message = "La capacidad es obligatoria")
        @Positive(message = "La capacidad debe ser mayor a 0")
        Integer capacity,

        @NotBlank(message = "La ubicacion es obligatoria")
        @Size(max = 200)
        String location,

        @NotNull(message = "La tarifa por hora es obligatoria")
        @Positive(message = "La tarifa por hora debe ser mayor a 0")
        @Digits(integer = 8, fraction = 2, message = "La tarifa admite maximo 8 digitos enteros y 2 decimales")
        BigDecimal hourlyRate
) {
}