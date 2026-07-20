package com.coworking.api.controller;

import com.coworking.api.config.ClockConfig;
import com.coworking.api.config.SecurityConfig;
import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.dto.request.ReservationRequest;
import com.coworking.api.dto.response.ReservationResponse;
import com.coworking.api.mapper.ReservationMapper;
import com.coworking.api.security.JwtAuthenticationFilter;
import com.coworking.api.security.JwtService;
import com.coworking.api.security.RestAccessDeniedHandler;
import com.coworking.api.security.RestAuthenticationEntryPoint;
import com.coworking.api.service.ReservationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ClockConfig.class})
class ReservationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReservationService reservationService;

    @MockitoBean
    private ReservationMapper reservationMapper;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    private Reservation buildReservation() {
        return Reservation.builder().id(1L).status(ReservationStatus.PENDING).totalCost(new BigDecimal("20.00")).build();
    }

    private ReservationResponse buildReservationResponse(ReservationStatus status) {
        return new ReservationResponse(1L, 10L, "Sala Ceiba", 20L, "ana.lopez",
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(1).plusHours(2),
                status, new BigDecimal("20.00"), null);
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void create_conDatosValidos_devuelve201() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        ReservationRequest request = new ReservationRequest(10L, start, start.plusHours(2));
        when(reservationService.create(any(ReservationRequest.class), anyString())).thenReturn(buildReservation());
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.PENDING));

        mockMvc.perform(post("/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void create_conFechaFinAntesQueInicio_devuelve400() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        ReservationRequest invalid = new ReservationRequest(10L, start, start.minusHours(1));

        mockMvc.perform(post("/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_sinAutenticar_devuelve401() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        ReservationRequest request = new ReservationRequest(10L, start, start.plusHours(2));

        mockMvc.perform(post("/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void findAll_comoAdmin_devuelve200() throws Exception {
        when(reservationService.findAll()).thenReturn(List.of(buildReservation()));
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.PENDING));

        mockMvc.perform(get("/reservations"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void findAll_comoUsuarioNormal_devuelve403() throws Exception {
        mockMvc.perform(get("/reservations"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void findMine_devuelve200() throws Exception {
        when(reservationService.findMine("ana.lopez")).thenReturn(List.of(buildReservation()));
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.PENDING));

        mockMvc.perform(get("/reservations/me"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void findById_conReservaPropia_devuelve200() throws Exception {
        when(reservationService.findById(eq(1L), anyString(), anyBoolean())).thenReturn(buildReservation());
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.PENDING));

        mockMvc.perform(get("/reservations/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(username = "otro.usuario", roles = "USER")
    void confirm_conReservaDeOtroUsuario_devuelve403() throws Exception {
        when(reservationService.confirm(eq(1L), anyString(), anyBoolean()))
                .thenThrow(new AccessDeniedException("No tienes permiso para acceder a esta reserva"));

        mockMvc.perform(patch("/reservations/1/confirm"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void confirm_conReservaPropia_devuelve200() throws Exception {
        when(reservationService.confirm(eq(1L), anyString(), anyBoolean())).thenReturn(buildReservation());
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.CONFIRMED));

        mockMvc.perform(patch("/reservations/1/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    @WithMockUser(username = "ana.lopez", roles = "USER")
    void cancel_conReservaPropia_devuelve200() throws Exception {
        when(reservationService.cancel(eq(1L), anyString(), anyBoolean())).thenReturn(buildReservation());
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(buildReservationResponse(ReservationStatus.CANCELLED));

        mockMvc.perform(patch("/reservations/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
