package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CancelledState es un estado terminal: ninguna transicion deberia ser
 * valida desde aqui.
 */
class CancelledStateTest {

    private final CancelledState state = new CancelledState();

    @Test
    void status_devuelveCancelled() {
        assertThat(state.status()).isEqualTo(ReservationStatus.CANCELLED);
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
