package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.Space;
import com.coworking.api.exception.ReservationValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SpaceActiveValidatorTest {

    private final SpaceActiveValidator validator = new SpaceActiveValidator();

    @Test
    void doValidate_conEspacioActivo_noLanzaExcepcion() {
        Space space = Space.builder().name("Sala Ceiba").active(true).build();
        Reservation reservation = Reservation.builder().space(space).build();

        assertThatCode(() -> validator.validate(reservation)).doesNotThrowAnyException();
    }

    @Test
    void doValidate_conEspacioInactivo_lanzaReservationValidationException() {
        Space space = Space.builder().name("Sala Ceiba").active(false).build();
        Reservation reservation = Reservation.builder().space(space).build();

        assertThatThrownBy(() -> validator.validate(reservation))
                .isInstanceOf(ReservationValidationException.class)
                .hasMessageContaining("Sala Ceiba");
    }

    @Test
    void validate_conEspacioActivo_delegaAlSiguienteEslabonDeLaCadena() {
        Space space = Space.builder().name("Sala Ceiba").active(true).build();
        Reservation reservation = Reservation.builder().space(space).build();
        ReservationValidator next = mock(ReservationValidator.class);
        validator.setNext(next);

        validator.validate(reservation);

        verify(next).validate(reservation);
    }

    @Test
    void validate_conEspacioInactivo_noDelegaAlSiguienteEslabon() {
        Space space = Space.builder().name("Sala Ceiba").active(false).build();
        Reservation reservation = Reservation.builder().space(space).build();
        ReservationValidator next = mock(ReservationValidator.class);
        validator.setNext(next);

        assertThatThrownBy(() -> validator.validate(reservation))
                .isInstanceOf(ReservationValidationException.class);

        verifyNoInteractions(next);
    }
}
