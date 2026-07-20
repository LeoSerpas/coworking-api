package com.coworking.api.controller;

import com.coworking.api.config.ClockConfig;
import com.coworking.api.config.SecurityConfig;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.dto.request.SpaceRequest;
import com.coworking.api.dto.response.SpaceResponse;
import com.coworking.api.exception.DuplicateResourceException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.mapper.SpaceMapper;
import com.coworking.api.security.JwtAuthenticationFilter;
import com.coworking.api.security.JwtService;
import com.coworking.api.security.RestAccessDeniedHandler;
import com.coworking.api.security.RestAuthenticationEntryPoint;
import com.coworking.api.service.SpaceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * SpaceController tiene permisos MIXTOS: lectura (GET) abierta a
 * cualquier usuario autenticado (USER o ADMIN), pero
 * creacion/edicion/eliminacion restringida a ADMIN por metodo.
 */
@WebMvcTest(SpaceController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ClockConfig.class})
class SpaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SpaceService spaceService;

    @MockitoBean
    private SpaceMapper spaceMapper;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    private Space buildSpace() {
        return Space.builder().id(10L).name("Sala Ceiba").type(SpaceType.SALA_REUNIONES).capacity(8)
                .location("Piso 1").hourlyRate(new BigDecimal("10.00")).active(true).build();
    }

    private SpaceResponse buildSpaceResponse() {
        return new SpaceResponse(10L, "Sala Ceiba", SpaceType.SALA_REUNIONES, 8, "Piso 1",
                new BigDecimal("10.00"), true, null);
    }

    private SpaceRequest buildSpaceRequest() {
        return new SpaceRequest("Sala Ceiba", SpaceType.SALA_REUNIONES, 8, "Piso 1", new BigDecimal("10.00"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void findAll_comoUsuarioNormal_devuelve200() throws Exception {
        when(spaceService.findAll()).thenReturn(List.of(buildSpace()));
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(get("/spaces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Sala Ceiba"));
    }

    @Test
    void findAll_sinAutenticar_devuelve401() throws Exception {
        mockMvc.perform(get("/spaces"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void findById_conIdExistente_devuelve200() throws Exception {
        when(spaceService.findById(10L)).thenReturn(buildSpace());
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(get("/spaces/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sala Ceiba"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void findById_conIdInexistente_devuelve404() throws Exception {
        when(spaceService.findById(99L)).thenThrow(new ResourceNotFoundException("Espacio no encontrado con id 99"));

        mockMvc.perform(get("/spaces/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void update_comoAdmin_devuelve200() throws Exception {
        when(spaceService.update(org.mockito.ArgumentMatchers.eq(10L), any(SpaceRequest.class))).thenReturn(buildSpace());
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(put("/spaces/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildSpaceRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sala Ceiba"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void activate_comoAdmin_devuelve200() throws Exception {
        when(spaceService.setActive(10L, true)).thenReturn(buildSpace());
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(patch("/spaces/10/activate"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_comoAdmin_devuelve201() throws Exception {
        when(spaceService.create(any(SpaceRequest.class))).thenReturn(buildSpace());
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(post("/spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildSpaceRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Sala Ceiba"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void create_comoUsuarioNormal_devuelve403() throws Exception {
        mockMvc.perform(post("/spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildSpaceRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_conDatosInvalidos_devuelve400() throws Exception {
        SpaceRequest invalid = new SpaceRequest("", null, -1, "", BigDecimal.ZERO);

        mockMvc.perform(post("/spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_conNombreYUbicacionDuplicados_devuelve409() throws Exception {
        when(spaceService.create(any(SpaceRequest.class)))
                .thenThrow(new DuplicateResourceException("ya existe un espacio con ese nombre y ubicacion"));

        mockMvc.perform(post("/spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildSpaceRequest())))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deactivate_comoAdmin_devuelve200() throws Exception {
        when(spaceService.setActive(10L, false)).thenReturn(buildSpace());
        when(spaceMapper.toResponse(any(Space.class))).thenReturn(buildSpaceResponse());

        mockMvc.perform(patch("/spaces/10/deactivate"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void deactivate_comoUsuarioNormal_devuelve403() throws Exception {
        mockMvc.perform(patch("/spaces/10/deactivate"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_comoAdmin_devuelve204() throws Exception {
        mockMvc.perform(delete("/spaces/10"))
                .andExpect(status().isNoContent());
    }
}
