package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;

/**
 * Patron Chain of Responsibility (GoF). Cada validador de la cadena
 * revisa UNA regla de negocio especifica y, si pasa, delega al
 * siguiente eslabon. Agregar una regla nueva es agregar una clase
 * nueva a la cadena, sin tocar las validaciones existentes - la
 * alternativa (un metodo con varios "if" seguidos) mezclaria todas
 * las reglas en un solo lugar, dificultando agregar/quitar/reordenar
 * validaciones sin arriesgar romper las demas.
 */

public interface ReservationValidator {

    void setNext(ReservationValidator next);

    void validate(Reservation reservation);

}
