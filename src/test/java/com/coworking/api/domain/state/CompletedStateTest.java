package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CompletedState es un estado terminal: ninguna transicion deberia ser
 * valida desde aqui.
 */
class CompletedStateTest {

    private final CompletedState state = new CompletedState();

    @Test
    void status_devuelveCompleted() {
        assertThat(state.status()).isEqualTo(ReservationStatus.COMPLETED);
    }

    @Test
    void confirm_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::confirm)
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void cancel_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::cancel)
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void complete_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::complete)
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void markPendingPayment_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::markPendingPayment)
                .isInstanceOf(InvalidReservationStateException.class);
    }
}
