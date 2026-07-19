package com.coworking.api.service.impl;

import com.coworking.api.domain.Reservation;
import com.coworking.api.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Simula el envio de un correo de confirmacion. En un entorno real aqui
 * iria la integracion con un proveedor de email (SES, SendGrid, etc);
 * para el alcance de esta prueba tecnica se deja como log, tal como
 * permite el enunciado ("puede ser un log o un mock").
 */
@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    @Override
    public void sendReservationConfirmedEmail(Reservation reservation) {
        log.info("[EMAIL SIMULADO] Para: {} | Asunto: Reserva confirmada | "
                        + "Espacio: {} | Horario: {} - {} | Costo: {}",
                reservation.getUser().getEmail(),
                reservation.getSpace().getName(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getTotalCost());

        // Simula la latencia real de un proveedor externo de correo, para
        // demostrar que esto NO bloquea el hilo que atiende el request
        // HTTP (gracias a @Async en el listener que llama este metodo).
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        log.info("[EMAIL SIMULADO] Correo enviado correctamente a {}", reservation.getUser().getEmail());
    }
}