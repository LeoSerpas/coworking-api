package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.exception.ReservationValidationException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class ReservationNotExpiredValidator extends AbstractReservationValidator {

    private final Clock clock;

    public ReservationNotExpiredValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected void doValidate(Reservation reservation) {
        if (reservation.getStartTime().isBefore(LocalDateTime.now(clock))) {
            throw new ReservationValidationException(
                    "No se puede confirmar: el horario de la reserva ya paso");
        }
    }
}