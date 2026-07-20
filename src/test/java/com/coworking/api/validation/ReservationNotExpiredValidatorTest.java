package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.exception.ReservationValidationException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Usa un Clock fijo (no el reloj real de la maquina) para poder probar
 * de forma deterministica el caso limite de una reserva cuyo horario ya
 * paso, tal como documenta el README sobre la inyeccion de Clock.
 */
class ReservationNotExpiredValidatorTest {

    private static final ZoneId ZONE = ZoneId.of("America/El_Salvador");
    private static final Instant NOW_INSTANT = Instant.parse("2026-07-20T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW_INSTANT, ZONE);

    private final ReservationNotExpiredValidator validator = new ReservationNotExpiredValidator(FIXED_CLOCK);

    @Test
    void doValidate_conHorarioFuturo_noLanzaExcepcion() {
        LocalDateTime future = LocalDateTime.now(FIXED_CLOCK).plusHours(1);
        Reservation reservation = Reservation.builder().startTime(future).build();

        assertThatCode(() -> validator.validate(reservation)).doesNotThrowAnyException();
    }

    @Test
    void doValidate_conHorarioYaPasado_lanzaReservationValidationException() {
        LocalDateTime past = LocalDateTime.now(FIXED_CLOCK).minusHours(1);
        Reservation reservation = Reservation.builder().startTime(past).build();

        assertThatThrownBy(() -> validator.validate(reservation))
                .isInstanceOf(ReservationValidationException.class);
    }

    @Test
    void doValidate_conHorarioExactamenteAhora_noLanzaExcepcion() {
        LocalDateTime now = LocalDateTime.now(FIXED_CLOCK);
        Reservation reservation = Reservation.builder().startTime(now).build();

        assertThatCode(() -> validator.validate(reservation)).doesNotThrowAnyException();
    }
}
