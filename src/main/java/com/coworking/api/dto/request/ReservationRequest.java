package com.coworking.api.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ReservationRequest(

        @NotNull(message = "El id del espacio es obligatorio")
        Long spaceId,

        @NotNull(message = "La fecha/hora de inicio es obligatoria")
        @Future(message = "La fecha/hora de inicio debe ser en el futuro")
        LocalDateTime startTime,

        @NotNull(message = "La fecha/hora de fin es obligatoria")
        @Future(message = "La fecha/hora de fin debe ser en el futuro")
        LocalDateTime endTime
) {
        /**
         * Validacion cruzada entre dos campos (no se puede hacer con una
         * anotacion simple sobre un solo campo). Bean Validation reconoce
         * automaticamente cualquier metodo "isXxx()" que devuelva boolean
         * como una restriccion @AssertTrue - se ejecuta junto con las demas
         * validaciones del record, sin necesidad de codigo extra en el
         * controller o el servicio.
         */
        @AssertTrue(message = "La fecha/hora de fin debe ser posterior a la de inicio")
        public boolean isEndAfterStart() {
                if (startTime == null || endTime == null) {
                        return true; // @NotNull ya reporta el campo faltante por separado
                }
                return endTime.isAfter(startTime);
        }
}