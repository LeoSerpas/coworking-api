package com.coworking.api.controller;

import com.coworking.api.config.ClockConfig;
import com.coworking.api.config.SecurityConfig;
import com.coworking.api.domain.Role;
import com.coworking.api.dto.request.LoginRequest;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.response.AuthResponse;
import com.coworking.api.dto.response.UserResponse;
import com.coworking.api.security.JwtAuthenticationFilter;
import com.coworking.api.security.JwtService;
import com.coworking.api.security.RestAccessDeniedHandler;
import com.coworking.api.security.RestAuthenticationEntryPoint;
import com.coworking.api.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de la capa web de AuthController con @WebMvcTest: arranca solo el
 * contexto MVC (sin JPA, sin base de datos), mockeando AuthService con
 * @MockitoBean. Se importa la configuracion de seguridad real
 * (SecurityConfig + filtro JWT + manejadores de error) para que /auth/**
 * se comporte exactamente como en produccion (publico, sin autenticacion).
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ClockConfig.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    // Dependencias que SecurityConfig/JwtAuthenticationFilter necesitan
    // para poder construirse dentro del contexto reducido de @WebMvcTest.
    // No se stubbean: las peticiones a /auth/** son publicas y nunca
    // llevan header Authorization en estos tests, asi que el filtro las
    // deja pasar sin llegar a usarlas.
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    private AuthResponse buildAuthResponse() {
        UserResponse userResponse = new UserResponse(1L, "Ana Lopez", "ana.lopez", "ana@example.com", Role.USER, true, null);
        return new AuthResponse("jwt-token", "Bearer", 1800L, userResponse);
    }

    @Test
    void register_conDatosValidos_devuelve201ConElToken() throws Exception {
        RegisterRequest request = new RegisterRequest("Ana Lopez", "ana.lopez", "ana@example.com", "Password1");
        when(authService.register(request)).thenReturn(buildAuthResponse());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.username").value("ana.lopez"));
    }

    @Test
    void register_conCamposInvalidos_devuelve400YNoLlamaAlServicio() throws Exception {
        RegisterRequest invalid = new RegisterRequest("", "ab", "no-es-un-email", "corta");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void login_conCredencialesValidas_devuelve200ConElToken() throws Exception {
        LoginRequest request = new LoginRequest("ana.lopez", "Password1");
        when(authService.login(request)).thenReturn(buildAuthResponse());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void login_conCredencialesInvalidas_devuelve401() throws Exception {
        LoginRequest request = new LoginRequest("ana.lopez", "wrong-password");
        when(authService.login(any(LoginRequest.class))).thenThrow(new BadCredentialsException("Credenciales invalidas"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales invalidas"));
    }

    @Test
    void login_conUsernameEnBlanco_devuelve400YNoLlamaAlServicio() throws Exception {
        LoginRequest invalid = new LoginRequest("", "");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
}
