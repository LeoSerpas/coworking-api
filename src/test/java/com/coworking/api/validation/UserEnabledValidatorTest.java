package com.coworking.api.validation;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.exception.ReservationValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class UserEnabledValidatorTest {

    private final UserEnabledValidator validator = new UserEnabledValidator();

    @Test
    void doValidate_conUsuarioHabilitado_noLanzaExcepcion() {
        User user = User.builder().username("ana.lopez").role(Role.USER).enabled(true).build();
        Reservation reservation = Reservation.builder().user(user).build();

        assertThatCode(() -> validator.validate(reservation)).doesNotThrowAnyException();
    }

    @Test
    void doValidate_conUsuarioDeshabilitado_lanzaReservationValidationException() {
        User user = User.builder().username("ana.lopez").role(Role.USER).enabled(false).build();
        Reservation reservation = Reservation.builder().user(user).build();

        assertThatThrownBy(() -> validator.validate(reservation))
                .isInstanceOf(ReservationValidationException.class);
    }

    @Test
    void validate_conUsuarioHabilitado_delegaAlSiguienteEslabonDeLaCadena() {
        User user = User.builder().username("ana.lopez").role(Role.USER).enabled(true).build();
        Reservation reservation = Reservation.builder().user(user).build();
        ReservationValidator next = mock(ReservationValidator.class);
        validator.setNext(next);

        validator.validate(reservation);

        verify(next).validate(reservation);
    }

    @Test
    void validate_conUsuarioDeshabilitado_noDelegaAlSiguienteEslabon() {
        User user = User.builder().username("ana.lopez").role(Role.USER).enabled(false).build();
        Reservation reservation = Reservation.builder().user(user).build();
        ReservationValidator next = mock(ReservationValidator.class);
        validator.setNext(next);

        assertThatThrownBy(() -> validator.validate(reservation))
                .isInstanceOf(ReservationValidationException.class);

        verifyNoInteractions(next);
    }
}
