package com.coworking.api.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Las excepciones de negocio son clases simples con un solo constructor
 * (mensaje -> RuntimeException). Cobertura rapida: instanciar cada una y
 * verificar que getMessage() devuelve el mensaje original.
 */
class CustomExceptionsTest {

    @Test
    void duplicateResourceException_conservaElMensaje() {
        DuplicateResourceException ex = new DuplicateResourceException("username ya en uso");
        assertThat(ex.getMessage()).isEqualTo("username ya en uso");
    }

    @Test
    void overlappingReservationException_conservaElMensaje() {
        OverlappingReservationException ex = new OverlappingReservationException("horario solapado");
        assertThat(ex.getMessage()).isEqualTo("horario solapado");
    }

    @Test
    void resourceInUseException_conservaElMensaje() {
        ResourceInUseException ex = new ResourceInUseException("tiene reservas asociadas");
        assertThat(ex.getMessage()).isEqualTo("tiene reservas asociadas");
    }

    @Test
    void resourceNotFoundException_conservaElMensaje() {
        ResourceNotFoundException ex = new ResourceNotFoundException("no encontrado");
        assertThat(ex.getMessage()).isEqualTo("no encontrado");
    }

    @Test
    void invalidReservationStateException_conservaElMensaje() {
        InvalidReservationStateException ex = new InvalidReservationStateException("transicion invalida");
        assertThat(ex.getMessage()).isEqualTo("transicion invalida");
    }

    @Test
    void reservationValidationException_conservaElMensaje() {
        ReservationValidationException ex = new ReservationValidationException("regla de negocio incumplida");
        assertThat(ex.getMessage()).isEqualTo("regla de negocio incumplida");
    }
}
