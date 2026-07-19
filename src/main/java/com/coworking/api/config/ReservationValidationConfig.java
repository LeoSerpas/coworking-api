package com.coworking.api.config;

import com.coworking.api.validation.ReservationNotExpiredValidator;
import com.coworking.api.validation.ReservationValidator;
import com.coworking.api.validation.SpaceActiveValidator;
import com.coworking.api.validation.UserEnabledValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Arma el orden de la cadena. Este es el UNICO lugar donde se decide
 * en que secuencia se ejecutan los validadores - cambiar el orden es
 * cambiar 2 lineas aqui, sin tocar ninguna clase de validacion.
 *
 * El bean se llama "reservationValidationChain" a proposito: como hay
 * varios beans de tipo ReservationValidator (cada validador tambien es
 * un @Component), Spring resuelve la inyeccion por nombre de campo
 * cuando hay ambiguedad de tipo - ReservationServiceImpl declara su
 * campo con este mismo nombre para que Spring lo conecte sin
 * necesidad de @Qualifier explicito.
 */
@Configuration
public class ReservationValidationConfig {

    @Bean
    public ReservationValidator reservationValidationChain(SpaceActiveValidator spaceActiveValidator,
                                                             UserEnabledValidator userEnabledValidator,
                                                             ReservationNotExpiredValidator reservationNotExpiredValidator) {
        spaceActiveValidator.setNext(userEnabledValidator);
        userEnabledValidator.setNext(reservationNotExpiredValidator);
        return spaceActiveValidator;
    }
}