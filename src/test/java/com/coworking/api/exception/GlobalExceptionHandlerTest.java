package com.coworking.api.exception;

import com.coworking.api.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifica que cada @ExceptionHandler de GlobalExceptionHandler traduce
 * su excepcion al status HTTP correcto y arma el ApiError con el mismo
 * formato uniforme. Se instancia directamente (sin @RestControllerAdvice
 * ni contexto de Spring): el mecanismo de despacho de @ExceptionHandler
 * es responsabilidad de Spring MVC, no de esta clase - lo que vale la
 * pena probar aqui es la logica de cada metodo en si.
 */
class GlobalExceptionHandlerTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-07-20T12:00:00Z"), ZoneId.of("UTC"));

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler(FIXED_CLOCK);
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/v1/test");
    }

    @Test
    void handleNotFound_devuelve404() {
        ResponseEntity<ApiError> response = handler.handleNotFound(new ResourceNotFoundException("no existe"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("no existe");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/test");
    }

    @Test
    void handleDuplicate_devuelve409() {
        ResponseEntity<ApiError> response = handler.handleDuplicate(new DuplicateResourceException("duplicado"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void handleBadCredentials_devuelve401ConMensajeGenerico() {
        ResponseEntity<ApiError> response =
                handler.handleBadCredentials(new BadCredentialsException("detalle interno"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        // El mensaje NUNCA revela si fallo el username o el password.
        assertThat(response.getBody().message()).isEqualTo("Credenciales invalidas");
    }

    @Test
    void handleDisabledAccount_devuelve403() {
        ResponseEntity<ApiError> response = handler.handleDisabledAccount(new DisabledException("deshabilitada"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleAccessDenied_devuelve403() {
        ResponseEntity<ApiError> response =
                handler.handleAccessDenied(new AccessDeniedException("sin permiso"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleValidation_devuelve400ConListaDeErroresPorCampo() throws NoSuchMethodException {
        MethodParameter methodParameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummyTarget", String.class), 0);
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "registerRequest");
        bindingResult.addError(new FieldError("registerRequest", "name", "El nombre es obligatorio"));
        bindingResult.addError(new FieldError("registerRequest", "email", "El email no tiene un formato valido"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ApiError> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().details())
                .containsExactlyInAnyOrder(
                        "name: El nombre es obligatorio",
                        "email: El email no tiene un formato valido");
    }

    @Test
    void handleIllegalArgument_devuelve400() {
        ResponseEntity<ApiError> response =
                handler.handleIllegalArgument(new IllegalArgumentException("argumento invalido"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleGeneric_devuelve500SinExponerElDetalleInterno() {
        when(request.getMethod()).thenReturn("GET");
        ResponseEntity<ApiError> response = handler.handleGeneric(new RuntimeException("detalle sensible interno"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().message()).isEqualTo("Ocurrio un error inesperado");
        assertThat(response.getBody().message()).doesNotContain("detalle sensible interno");
    }

    @Test
    void handleInvalidReservationState_devuelve409() {
        ResponseEntity<ApiError> response =
                handler.handleInvalidReservationState(new InvalidReservationStateException("estado invalido"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void handleOverlappingReservation_devuelve409() {
        ResponseEntity<ApiError> response =
                handler.handleOverlappingReservation(new OverlappingReservationException("solapada"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void handleReservationValidation_devuelve400() {
        ResponseEntity<ApiError> response =
                handler.handleReservationValidation(new ReservationValidationException("regla incumplida"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleResourceInUse_devuelve409() {
        ResponseEntity<ApiError> response =
                handler.handleResourceInUse(new ResourceInUseException("en uso"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @SuppressWarnings("unused")
    private void dummyTarget(String value) {
        // Metodo dummy: solo existe para poder construir un MethodParameter
        // valido al armar un MethodArgumentNotValidException de prueba.
    }
}
