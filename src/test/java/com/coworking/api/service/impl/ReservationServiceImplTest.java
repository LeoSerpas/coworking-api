package com.coworking.api.service.impl;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.domain.User;
import com.coworking.api.dto.request.ReservationRequest;
import com.coworking.api.event.ReservationConfirmedEvent;
import com.coworking.api.exception.InvalidReservationStateException;
import com.coworking.api.exception.OverlappingReservationException;
import com.coworking.api.exception.ReservationValidationException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.payment.PaymentGatewayClient;
import com.coworking.api.payment.mock.PaymentValidationResponse;
import com.coworking.api.repository.ReservationRepository;
import com.coworking.api.repository.SpaceRepository;
import com.coworking.api.repository.UserRepository;
import com.coworking.api.validation.ReservationValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios de ReservationServiceImpl: calculo de costo, fail-fast
 * antes de llamar al gateway de pago cuando la reserva no es confirmable,
 * el flujo aprobado vs fallback (PENDING_PAYMENT), permisos dueno/ADMIN,
 * y la cancelacion en cascada. Todas las dependencias (repositorios,
 * publisher de eventos, cliente de pago, cadena de validacion) van
 * mockeadas - sin Spring, sin base de datos.
 */
@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private PaymentGatewayClient paymentGatewayClient;

    @Mock
    private ReservationValidator reservationValidationChain;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private Space space;
    private User user;

    @BeforeEach
    void setUp() {
        space = Space.builder()
                .id(10L)
                .name("Sala Ceiba")
                .type(SpaceType.SALA_REUNIONES)
                .capacity(8)
                .location("Piso 1")
                .hourlyRate(new BigDecimal("10.00"))
                .active(true)
                .build();

        user = User.builder()
                .id(20L)
                .name("Ana Lopez")
                .username("ana.lopez")
                .email("ana@example.com")
                .password("hashed")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    // ---------------------------------------------------------------
    // create()
    // ---------------------------------------------------------------

    @Test
    void create_conDatosValidos_calculaCostoYGuardaReservaEnEstadoPending() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(2); // 2 horas exactas * 10.00/h = 20.00
        ReservationRequest request = new ReservationRequest(10L, start, end);

        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(space));
        when(reservationRepository.findOverlapping(10L, start, end)).thenReturn(List.of());
        when(userRepository.findByUsername("ana.lopez")).thenReturn(Optional.of(user));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = reservationService.create(request, "ana.lopez");

        assertThat(created.getStatus()).isEqualTo(ReservationStatus.PENDING);
        assertThat(created.getTotalCost()).isEqualByComparingTo("20.00");
        assertThat(created.getSpace()).isEqualTo(space);
        assertThat(created.getUser()).isEqualTo(user);
    }

    @Test
    void create_conDuracionNoEntera_calculaCostoProporcionalRedondeado() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusMinutes(90); // 1.5 horas * 10.00/h = 15.00
        ReservationRequest request = new ReservationRequest(10L, start, end);

        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(space));
        when(reservationRepository.findOverlapping(10L, start, end)).thenReturn(List.of());
        when(userRepository.findByUsername("ana.lopez")).thenReturn(Optional.of(user));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation created = reservationService.create(request, "ana.lopez");

        assertThat(created.getTotalCost()).isEqualByComparingTo("15.00");
    }

    @Test
    void create_conEspacioInexistente_lanzaResourceNotFoundException() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        ReservationRequest request = new ReservationRequest(10L, start, start.plusHours(1));
        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request, "ana.lopez"))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void create_conEspacioInactivo_lanzaIllegalArgumentExceptionSinVerificarSolapamiento() {
        space.setActive(false);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        ReservationRequest request = new ReservationRequest(10L, start, start.plusHours(1));
        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(space));

        assertThatThrownBy(() -> reservationService.create(request, "ana.lopez"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(reservationRepository, never()).findOverlapping(anyLong(), any(), any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_conHorarioSolapado_lanzaOverlappingReservationException() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(1);
        ReservationRequest request = new ReservationRequest(10L, start, end);
        Reservation existing = Reservation.builder().id(1L).status(ReservationStatus.PENDING).build();

        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(space));
        when(reservationRepository.findOverlapping(10L, start, end)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> reservationService.create(request, "ana.lopez"))
                .isInstanceOf(OverlappingReservationException.class);

        verify(userRepository, never()).findByUsername(any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void create_conUsuarioInexistente_lanzaResourceNotFoundException() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusHours(1);
        ReservationRequest request = new ReservationRequest(10L, start, end);

        when(spaceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(space));
        when(reservationRepository.findOverlapping(10L, start, end)).thenReturn(List.of());
        when(userRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservationService.create(request, "fantasma"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(reservationRepository, never()).save(any());
    }

    // ---------------------------------------------------------------
    // confirm() - fail-fast antes de llamar al pago
    // ---------------------------------------------------------------

    @Test
    void confirm_reservaYaConfirmada_fallaRapidoSinLlamarAlGatewayDePago() {
        Reservation reservation = buildReservation(1L, ReservationStatus.CONFIRMED, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.confirm(1L, "ana.lopez", false))
                .isInstanceOf(InvalidReservationStateException.class);

        verifyNoInteractions(paymentGatewayClient);
        verifyNoInteractions(reservationValidationChain);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void confirm_reservaCancelada_fallaRapidoSinLlamarAlGatewayDePago() {
        Reservation reservation = buildReservation(1L, ReservationStatus.CANCELLED, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.confirm(1L, "ana.lopez", false))
                .isInstanceOf(InvalidReservationStateException.class);

        verifyNoInteractions(paymentGatewayClient);
    }

    @Test
    void confirm_reservaCompletada_fallaRapidoSinLlamarAlGatewayDePago() {
        Reservation reservation = buildReservation(1L, ReservationStatus.COMPLETED, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.confirm(1L, "ana.lopez", false))
                .isInstanceOf(InvalidReservationStateException.class);

        verifyNoInteractions(paymentGatewayClient);
    }

    // ---------------------------------------------------------------
    // confirm() - cadena de validacion
    // ---------------------------------------------------------------

    @Test
    void confirm_conValidacionDeCadenaFallida_noLlamaAlGatewayDePago() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        doThrow(new ReservationValidationException("el espacio ya no esta activo"))
                .when(reservationValidationChain).validate(reservation);

        assertThatThrownBy(() -> reservationService.confirm(1L, "ana.lopez", false))
                .isInstanceOf(ReservationValidationException.class);

        verifyNoInteractions(paymentGatewayClient);
        verify(reservationRepository, never()).save(any());
    }

    // ---------------------------------------------------------------
    // confirm() - flujo aprobado vs fallback (PENDING_PAYMENT)
    // ---------------------------------------------------------------

    @Test
    void confirm_conPagoAprobado_confirmaLaReservaYPublicaElEvento() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        when(paymentGatewayClient.validate(1L, reservation.getTotalCost()))
                .thenReturn(new PaymentValidationResponse(true, "tx-123", "Pago aprobado"));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.confirm(1L, "ana.lopez", false);

        assertThat(result.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        verify(reservationValidationChain).validate(reservation);

        ArgumentCaptor<ReservationConfirmedEvent> eventCaptor = ArgumentCaptor.forClass(ReservationConfirmedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().reservation()).isEqualTo(result);
    }

    @Test
    void confirm_conPagoRechazado_dejaLaReservaEnPendingPaymentSinPublicarEvento() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        when(paymentGatewayClient.validate(1L, reservation.getTotalCost()))
                .thenReturn(new PaymentValidationResponse(false, null, "Servicio de pago no disponible"));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.confirm(1L, "ana.lopez", false);

        assertThat(result.getStatus()).isEqualTo(ReservationStatus.PENDING_PAYMENT);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void confirm_reintentoDesdePendingPaymentConPagoAprobado_confirmaLaReserva() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING_PAYMENT, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        when(paymentGatewayClient.validate(1L, reservation.getTotalCost()))
                .thenReturn(new PaymentValidationResponse(true, "tx-456", "Pago aprobado"));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.confirm(1L, "ana.lopez", false);

        assertThat(result.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        verify(eventPublisher).publishEvent(any(ReservationConfirmedEvent.class));
    }

    // ---------------------------------------------------------------
    // confirm()/cancel()/findById() - permisos dueno vs ADMIN
    // ---------------------------------------------------------------

    @Test
    void confirm_usuarioQueNoEsDuenoNiAdmin_lanzaAccessDeniedException() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.confirm(1L, "otro.usuario", false))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(paymentGatewayClient);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void confirm_adminPuedeConfirmarReservaDeOtroUsuario() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        when(paymentGatewayClient.validate(1L, reservation.getTotalCost()))
                .thenReturn(new PaymentValidationResponse(true, "tx-789", "Pago aprobado"));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.confirm(1L, "un.admin", true);

        assertThat(result.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void cancel_conDueno_cancelaLaReserva() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Reservation result = reservationService.cancel(1L, "ana.lopez", false);

        assertThat(result.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void cancel_usuarioQueNoEsDuenoNiAdmin_lanzaAccessDeniedException() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel(1L, "otro.usuario", false))
                .isInstanceOf(AccessDeniedException.class);

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void cancel_reservaYaCancelada_lanzaInvalidReservationStateException() {
        Reservation reservation = buildReservation(1L, ReservationStatus.CANCELLED, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.cancel(1L, "ana.lopez", false))
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void findById_usuarioQueNoEsDuenoNiAdmin_lanzaAccessDeniedException() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> reservationService.findById(1L, "otro.usuario", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void findById_admin_puedeVerReservaDeOtroUsuario() {
        Reservation reservation = buildReservation(1L, ReservationStatus.PENDING, user, space);
        when(reservationRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(reservation));

        Reservation result = reservationService.findById(1L, "un.admin", true);

        assertThat(result).isEqualTo(reservation);
    }

    // ---------------------------------------------------------------
    // cancelAllActiveForUser() - cancelacion en cascada
    // ---------------------------------------------------------------

    @Test
    void cancelAllActiveForUser_cancelaTodasLasReservasActivasDelUsuario() {
        Reservation pending = buildReservation(1L, ReservationStatus.PENDING, user, space);
        Reservation pendingPayment = buildReservation(2L, ReservationStatus.PENDING_PAYMENT, user, space);
        Reservation confirmed = buildReservation(3L, ReservationStatus.CONFIRMED, user, space);
        List<Reservation> active = List.of(pending, pendingPayment, confirmed);

        when(reservationRepository.findByUserIdAndStatusIn(
                eq(20L), eq(List.of(ReservationStatus.PENDING, ReservationStatus.PENDING_PAYMENT, ReservationStatus.CONFIRMED))))
                .thenReturn(active);

        reservationService.cancelAllActiveForUser(20L);

        assertThat(pending.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(pendingPayment.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(confirmed.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        verify(reservationRepository).saveAll(active);
    }

    @Test
    void cancelAllActiveForUser_sinReservasActivas_noGuardaNada() {
        when(reservationRepository.findByUserIdAndStatusIn(eq(20L), any())).thenReturn(List.of());

        reservationService.cancelAllActiveForUser(20L);

        verify(reservationRepository).saveAll(List.of());
    }

    // ---------------------------------------------------------------
    // existsForSpace() / existsForUser()
    // ---------------------------------------------------------------

    @Test
    void existsForSpace_delegaEnElRepositorio() {
        when(reservationRepository.existsBySpaceId(10L)).thenReturn(true);

        assertThat(reservationService.existsForSpace(10L)).isTrue();
    }

    @Test
    void existsForUser_delegaEnElRepositorio() {
        when(reservationRepository.existsByUserId(20L)).thenReturn(false);

        assertThat(reservationService.existsForUser(20L)).isFalse();
    }

    private Reservation buildReservation(Long id, ReservationStatus status, User owner, Space reservedSpace) {
        return Reservation.builder()
                .id(id)
                .space(reservedSpace)
                .user(owner)
                .startTime(LocalDateTime.now().plusDays(1))
                .endTime(LocalDateTime.now().plusDays(1).plusHours(2))
                .status(status)
                .totalCost(new BigDecimal("20.00"))
                .build();
    }
}
