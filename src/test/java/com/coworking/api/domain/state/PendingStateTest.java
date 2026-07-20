package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PendingStateTest {

    private final PendingState state = new PendingState();

    @Test
    void status_devuelvePending() {
        assertThat(state.status()).isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void confirm_transicionaAConfirmed() {
        assertThat(state.confirm()).isInstanceOf(ConfirmedState.class);
    }

    @Test
    void cancel_transicionaACancelled() {
        assertThat(state.cancel()).isInstanceOf(CancelledState.class);
    }

    @Test
    void markPendingPayment_transicionaAPendingPayment() {
        assertThat(state.markPendingPayment()).isInstanceOf(PendingPaymentState.class);
    }

    @Test
    void complete_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::complete)
                .isInstanceOf(InvalidReservationStateException.class);
    }
}
