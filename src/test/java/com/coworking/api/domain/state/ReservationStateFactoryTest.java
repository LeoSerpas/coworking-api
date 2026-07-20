package com.coworking.api.domain.state;

import com.coworking.api.domain.ReservationStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationStateFactoryTest {

    @Test
    void from_traduceCadaStatusAlObjetoDeEstadoCorrespondiente() {
        assertThat(ReservationStateFactory.from(ReservationStatus.PENDING)).isInstanceOf(PendingState.class);
        assertThat(ReservationStateFactory.from(ReservationStatus.PENDING_PAYMENT)).isInstanceOf(PendingPaymentState.class);
        assertThat(ReservationStateFactory.from(ReservationStatus.CONFIRMED)).isInstanceOf(ConfirmedState.class);
        assertThat(ReservationStateFactory.from(ReservationStatus.CANCELLED)).isInstanceOf(CancelledState.class);
        assertThat(ReservationStateFactory.from(ReservationStatus.COMPLETED)).isInstanceOf(CompletedState.class);
    }
}
