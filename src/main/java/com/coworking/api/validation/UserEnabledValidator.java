package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.exception.ReservationValidationException;
import org.springframework.stereotype.Component;

/**
 * Red de seguridad adicional: con la cancelacion en cascada al
 * deshabilitar un usuario (ver UserServiceImpl.setEnabled), en teoria
 * nunca deberia llegar aqui una reserva PENDING de un usuario
 * deshabilitado. Este validador cubre el caso de que, en el futuro,
 * exista otro camino para deshabilitar un usuario que no pase por ese
 * metodo.
 */
@Component
public class UserEnabledValidator extends AbstractReservationValidator {

    @Override
    protected void doValidate(Reservation reservation) {
        if (!reservation.getUser().isEnabled()) {
            throw new ReservationValidationException(
                    "No se puede confirmar: el usuario que hizo la reserva esta deshabilitado");
        }
    }
}