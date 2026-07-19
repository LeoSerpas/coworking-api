package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.exception.ReservationValidationException;
import org.springframework.stereotype.Component;

@Component
public class SpaceActiveValidator extends AbstractReservationValidator {

    @Override
    protected void doValidate(Reservation reservation) {
        if (!reservation.getSpace().isActive()) {
            throw new ReservationValidationException(
                    "No se puede confirmar: el espacio '" + reservation.getSpace().getName()
                            + "' ya no esta activo");
        }
    }
}