package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfirmedStateTest {

    private final ConfirmedState state = new ConfirmedState();

    @Test
    void status_devuelveConfirmed() {
        assertThat(state.status()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void cancel_transicionaACancelled() {
        assertThat(state.cancel()).isInstanceOf(CancelledState.class);
    }

    @Test
    void complete_transicionaACompleted() {
        assertThat(state.complete()).isInstanceOf(CompletedState.class);
    }

    @Test
    void confirm_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::confirm)
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void markPendingPayment_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::markPendingPayment)
                .isInstanceOf(InvalidReservationStateException.class);
    }
}
