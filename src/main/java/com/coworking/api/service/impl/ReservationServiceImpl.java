package com.coworking.api.service.impl;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.User;
import com.coworking.api.dto.request.ReservationRequest;
import com.coworking.api.event.ReservationConfirmedEvent;
import com.coworking.api.exception.OverlappingReservationException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.repository.ReservationRepository;
import com.coworking.api.repository.SpaceRepository;
import com.coworking.api.repository.UserRepository;
import com.coworking.api.service.ReservationService;
import com.coworking.api.validation.ReservationValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
@Transactional(readOnly = true)
public class ReservationServiceImpl implements ReservationService {

    private static final String RESERVATION_NOT_FOUND = "Reserva no encontrada con id ";

    private final ReservationRepository reservationRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    // El nombre de este campo DEBE coincidir con el nombre del @Bean en
    // ReservationValidationConfig ("reservationValidationChain"), ya que
    // hay varios beans de tipo ReservationValidator (cada validador
    // tambien es un @Component) y Spring necesita ese nombre exacto para
    // desambiguar cual inyectar aqui, sin necesidad de @Qualifier.
    private final ReservationValidator reservationValidationChain;

    @Override
    @Transactional
    public Reservation create(ReservationRequest request, String username) {
        // 1. Bloquea la fila del espacio: nadie mas puede reservarlo
        // concurrentemente mientras dure esta transaccion (ver
        // SpaceRepository.findByIdForUpdate).
        Space space = spaceRepository.findByIdForUpdate(request.spaceId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Espacio no encontrado con id " + request.spaceId()));

        if (!space.isActive()) {
            throw new IllegalArgumentException(
                    "El espacio '" + space.getName() + "' no esta disponible actualmente");
        }

        // 2. Con el lock ya tomado, es SEGURO verificar solapamiento:
        // ninguna otra transaccion puede insertar una reserva para este
        // espacio mientras tanto.
        List<Reservation> overlapping = reservationRepository.findOverlapping(
                space.getId(), request.startTime(), request.endTime());
        if (!overlapping.isEmpty()) {
            throw new OverlappingReservationException(
                    "El espacio '" + space.getName() + "' ya esta reservado en ese horario");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));

        BigDecimal totalCost = calculateCost(space.getHourlyRate(), request.startTime(), request.endTime());

        Reservation reservation = Reservation.builder()
                .space(space)
                .user(user)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .status(ReservationStatus.PENDING)
                .totalCost(totalCost)
                .build();

        // space y user ya estan completamente cargados (los acabamos de
        // traer arriba), no son proxies LAZY sin inicializar, asi que no
        // hace falta una consulta extra para poder mapear la respuesta.
        return reservationRepository.save(reservation);
    }

    @Override
    public List<Reservation> findMine(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        return reservationRepository.findByUserIdWithDetails(user.getId());
    }

    @Override
    public List<Reservation> findAll() {
        return reservationRepository.findAllWithDetails();
    }

    @Override
    public Reservation findById(Long id, String username, boolean isAdmin) {
        Reservation reservation = reservationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESERVATION_NOT_FOUND + id));
        assertOwnerOrAdmin(reservation, username, isAdmin);
        return reservation;
    }

    @Override
    @Transactional
    public Reservation cancel(Long id, String username, boolean isAdmin) {
        Reservation reservation = reservationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESERVATION_NOT_FOUND + id));
        assertOwnerOrAdmin(reservation, username, isAdmin);
        reservation.cancel(); // El patron State valida la transicion internamente
        return reservationRepository.save(reservation);
    }

    @Override
    @Transactional
    public Reservation confirm(Long id, String username, boolean isAdmin) {
        Reservation reservation = reservationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESERVATION_NOT_FOUND + id));
        assertOwnerOrAdmin(reservation, username, isAdmin);

        // Cadena de validaciones de negocio (Chain of Responsibility)
        // ANTES de intentar la transicion de estado: espacio activo,
        // usuario habilitado, horario no vencido.
        reservationValidationChain.validate(reservation);

        reservation.confirm(); // El patron State valida la transicion internamente
        Reservation saved = reservationRepository.save(reservation);

        // Se publica DENTRO de la transaccion, pero el listener (marcado
        // @TransactionalEventListener(AFTER_COMMIT) + @Async) solo se
        // ejecuta DESPUES de que el commit sea exitoso, y en un hilo
        // aparte que no bloquea esta respuesta HTTP.
        eventPublisher.publishEvent(new ReservationConfirmedEvent(saved));

        return saved;
    }

    @Override
    @Transactional
    public void cancelAllActiveForUser(Long userId) {
        List<Reservation> active = reservationRepository.findByUserIdAndStatusIn(
                userId, List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED));
        for (Reservation reservation : active) {
            reservation.cancel();
        }
        reservationRepository.saveAll(active);
    }

    @Override
    public boolean existsForSpace(Long spaceId) {
        return reservationRepository.existsBySpaceId(spaceId);
    }

    @Override
    public boolean existsForUser(Long userId) {
        return reservationRepository.existsByUserId(userId);
    }

    private void assertOwnerOrAdmin(Reservation reservation, String username, boolean isAdmin) {
        if (!isAdmin && !reservation.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("No tienes permiso para acceder a esta reserva");
        }
    }

    private BigDecimal calculateCost(BigDecimal hourlyRate, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        java.time.ZonedDateTime startZoned = start.atZone(java.time.ZoneId.systemDefault());
        java.time.ZonedDateTime endZoned = end.atZone(java.time.ZoneId.systemDefault());
        BigDecimal hours = BigDecimal.valueOf(Duration.between(startZoned, endZoned).toMinutes())
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        return hourlyRate.multiply(hours).setScale(2, RoundingMode.HALF_UP);
    }
}