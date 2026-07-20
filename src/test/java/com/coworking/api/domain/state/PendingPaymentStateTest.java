package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.exception.InvalidReservationStateException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * PendingPaymentState NO es un estado terminal: se puede reintentar
 * confirmar (si el pago se valida la proxima vez) o cancelar. Reintentar
 * el pago (markPendingPayment) es idempotente, no un error.
 */
class PendingPaymentStateTest {

    private final PendingPaymentState state = new PendingPaymentState();

    @Test
    void status_devuelvePendingPayment() {
        assertThat(state.status()).isEqualTo(ReservationStatus.PENDING_PAYMENT);
    }

    @Test
    void confirm_reintentoExitoso_transicionaAConfirmed() {
        assertThat(state.confirm()).isInstanceOf(ConfirmedState.class);
    }

    @Test
    void cancel_transicionaACancelled() {
        assertThat(state.cancel()).isInstanceOf(CancelledState.class);
    }

    @Test
    void markPendingPayment_esIdempotente_devuelveElMismoEstado() {
        assertThat(state.markPendingPayment()).isSameAs(state);
    }

    @Test
    void complete_esInvalido_lanzaInvalidReservationStateException() {
        assertThatThrownBy(state::complete)
                .isInstanceOf(InvalidReservationStateException.class);
    }
}
