package com.coworking.api.controller;

import com.coworking.api.config.ClockConfig;
import com.coworking.api.config.SecurityConfig;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.dto.request.UpdateUserRequest;
import com.coworking.api.dto.response.UserResponse;
import com.coworking.api.exception.ResourceInUseException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.mapper.UserMapper;
import com.coworking.api.security.JwtAuthenticationFilter;
import com.coworking.api.security.JwtService;
import com.coworking.api.security.RestAccessDeniedHandler;
import com.coworking.api.security.RestAuthenticationEntryPoint;
import com.coworking.api.service.UserService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * UserController es ADMIN-only en TODOS sus endpoints (@PreAuthorize a
 * nivel de clase). Estos tests verifican tanto el camino feliz como el
 * 403 cuando un USER normal intenta acceder, y el 401 cuando no hay
 * autenticacion - usando la configuracion de seguridad real importada
 * (no los defaults de @WebMvcTest).
 */
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ClockConfig.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserMapper userMapper;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    private User buildUser() {
        return User.builder().id(1L).name("Ana Lopez").username("ana.lopez")
                .email("ana@example.com").password("hashed").role(Role.USER).enabled(true).build();
    }

    private UserResponse buildUserResponse() {
        return new UserResponse(1L, "Ana Lopez", "ana.lopez", "ana@example.com", Role.USER, true, null);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void findAll_comoAdmin_devuelve200() throws Exception {
        when(userService.findAll()).thenReturn(List.of(buildUser()));
        when(userMapper.toResponse(any(User.class))).thenReturn(buildUserResponse());

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("ana.lopez"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void findAll_comoUsuarioNormal_devuelve403() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void findAll_sinAutenticar_devuelve401() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void findById_conIdExistente_devuelve200() throws Exception {
        when(userService.findById(1L)).thenReturn(buildUser());
        when(userMapper.toResponse(any(User.class))).thenReturn(buildUserResponse());

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana.lopez"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void findById_conIdInexistente_devuelve404() throws Exception {
        when(userService.findById(99L)).thenThrow(new ResourceNotFoundException("Usuario no encontrado con id 99"));

        mockMvc.perform(get("/users/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void update_conDatosValidos_devuelve200() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest("Nuevo Nombre", "nuevo@example.com");
        when(userService.update(eq(1L), any(UpdateUserRequest.class))).thenReturn(buildUser());
        when(userMapper.toResponse(any(User.class))).thenReturn(buildUserResponse());

        mockMvc.perform(put("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void update_conEmailInvalido_devuelve400() throws Exception {
        UpdateUserRequest invalid = new UpdateUserRequest("Nombre", "no-es-un-email");

        mockMvc.perform(put("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void enable_devuelve200() throws Exception {
        when(userService.setEnabled(1L, true)).thenReturn(buildUser());
        when(userMapper.toResponse(any(User.class))).thenReturn(buildUserResponse());

        mockMvc.perform(patch("/users/1/enable"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void disable_devuelve200() throws Exception {
        when(userService.setEnabled(1L, false)).thenReturn(buildUser());
        when(userMapper.toResponse(any(User.class))).thenReturn(buildUserResponse());

        mockMvc.perform(patch("/users/1/disable"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_conUsuarioSinReservas_devuelve204() throws Exception {
        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_conUsuarioConReservasAsociadas_devuelve409() throws Exception {
        org.mockito.Mockito.doThrow(new ResourceInUseException("tiene reservas asociadas"))
                .when(userService).delete(anyLong());

        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isConflict());
    }
}
