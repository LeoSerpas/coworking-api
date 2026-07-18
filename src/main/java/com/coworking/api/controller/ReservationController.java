package com.coworking.api.controller;

import com.coworking.api.domain.Reservation;
import com.coworking.api.dto.request.ReservationRequest;
import com.coworking.api.dto.response.ReservationResponse;
import com.coworking.api.mapper.ReservationMapper;
import com.coworking.api.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservas", description = "Gestion de reservas de espacios")
public class ReservationController {

    private final ReservationService reservationService;
    private final ReservationMapper reservationMapper;

    @Operation(summary = "Crear una reserva")
    @PostMapping
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request,
                                                        Authentication authentication) {
        Reservation reservation = reservationService.create(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationMapper.toResponse(reservation));
    }

    @Operation(summary = "Listar mis reservas")
    @GetMapping("/me")
    public ResponseEntity<List<ReservationResponse>> findMine(Authentication authentication) {
        List<ReservationResponse> response = reservationService.findMine(authentication.getName()).stream()
                .map(reservationMapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar todas las reservas (solo ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> findAll() {
        List<ReservationResponse> response = reservationService.findAll().stream()
                .map(reservationMapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Ver una reserva por id (propia, o cualquiera si es ADMIN)")
    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> findById(@PathVariable Long id, Authentication authentication) {
        Reservation reservation = reservationService.findById(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.ok(reservationMapper.toResponse(reservation));
    }

    @Operation(summary = "Cancelar una reserva (propia, o cualquiera si es ADMIN)")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ReservationResponse> cancel(@PathVariable Long id, Authentication authentication) {
        Reservation reservation = reservationService.cancel(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.ok(reservationMapper.toResponse(reservation));
    }

    @Operation(summary = "Confirmar una reserva (propia, o cualquiera si es ADMIN)")
    @PatchMapping("/{id}/confirm")
    public ResponseEntity<ReservationResponse> confirm(@PathVariable Long id, Authentication authentication) {
        Reservation reservation = reservationService.confirm(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.ok(reservationMapper.toResponse(reservation));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}