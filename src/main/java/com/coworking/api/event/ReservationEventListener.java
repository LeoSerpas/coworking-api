package com.coworking.api.event;

import com.coworking.api.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * @TransactionalEventListener(phase = AFTER_COMMIT): el listener SOLO se
 * dispara si la transaccion que publico el evento termino con exito
 * (COMMIT). Si algo falla despues de confirmar la reserva y la
 * transaccion se revierte, el correo NUNCA se envia - no tiene sentido
 * notificar algo que no se llego a guardar.
 *
 * @Async: ademas de esperar al commit, la ejecucion real del metodo
 * corre en un hilo aparte (ver AsyncConfig), asi que el hilo que
 * atendio el request HTTP no espera a que "termine de enviarse el
 * correo" para responder.
 */
@Component
@RequiredArgsConstructor
public class ReservationEventListener {

    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationConfirmed(ReservationConfirmedEvent event) {
        notificationService.sendReservationConfirmedEmail(event.reservation());
    }
}