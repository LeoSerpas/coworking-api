package com.coworking.api.event;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.domain.User;
import com.coworking.api.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;

/**
 * Verifica que, al recibir el evento, el listener delega en
 * NotificationService.sendReservationConfirmedEmail con la reserva del
 * evento. La orquestacion real de @Async/@TransactionalEventListener
 * (AFTER_COMMIT) es responsabilidad del contenedor de Spring, no de esta
 * clase - lo que vale la pena probar aqui es que el metodo, al invocarse,
 * llama a la dependencia correcta con los datos correctos.
 */
@ExtendWith(MockitoExtension.class)
class ReservationEventListenerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ReservationEventListener listener;

    @Test
    void onReservationConfirmed_llamaANotificationServiceConLaReservaDelEvento() {
        User user = User.builder()
                .id(1L).name("Ana Lopez").username("ana.lopez").email("ana@example.com")
                .password("hashed").role(Role.USER).enabled(true).build();
        Space space = Space.builder()
                .id(10L).name("Sala Ceiba").type(SpaceType.SALA_REUNIONES).capacity(8)
                .location("Piso 1").hourlyRate(new BigDecimal("10.00")).active(true).build();
        Reservation reservation = Reservation.builder()
                .id(100L).space(space).user(user)
                .startTime(LocalDateTime.now().plusDays(1))
                .endTime(LocalDateTime.now().plusDays(1).plusHours(2))
                .status(ReservationStatus.CONFIRMED)
                .totalCost(new BigDecimal("20.00"))
                .build();

        listener.onReservationConfirmed(new ReservationConfirmedEvent(reservation));

        verify(notificationService).sendReservationConfirmedEmail(reservation);
    }
}
