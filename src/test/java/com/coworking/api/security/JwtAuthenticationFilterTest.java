package com.coworking.api.security;

import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de JwtAuthenticationFilter, invocando doFilterInternal
 * directamente (metodo protected, accesible desde el mismo paquete).
 * JwtService y UserDetailsService van mockeados; el foco es la logica
 * propia del filtro: cuando delega, cuando bloquea, y cuando limpia el
 * contexto de seguridad.
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-07-20T12:00:00Z"), ZoneId.of("UTC"));

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtService, userDetailsService, objectMapper, FIXED_CLOCK);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilterInternal_sinHeaderDeAutorizacion_soloDelegaAlSiguienteFiltro() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void doFilterInternal_conHeaderSinPrefijoBearer_soloDelegaAlSiguienteFiltro() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic algo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void doFilterInternal_conTokenValidoYUsuarioHabilitado_autenticaElRequest() throws Exception {
        User user = buildUser(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("valid-token")).thenReturn("ana.lopez");
        when(userDetailsService.loadUserByUsername("ana.lopez")).thenReturn(user);
        when(jwtService.isTokenValid("valid-token", user)).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(user);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_conUsuarioDeshabilitado_devuelve403YNoContinuaLaCadena() throws Exception {
        User disabledUser = buildUser(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/reservations/me");
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("valid-token")).thenReturn("ana.lopez");
        when(userDetailsService.loadUserByUsername("ana.lopez")).thenReturn(disabledUser);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("deshabilitada");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        // El request NUNCA llega al controller: la cadena se corta aqui.
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void doFilterInternal_conTokenMalformado_limpiaElContextoYContinuaLaCadena() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token-invalido");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("token-invalido")).thenThrow(new RuntimeException("token malformado"));

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_conTokenQueYaNoEsValido_noAutenticaPeroContinuaLaCadena() throws Exception {
        User user = buildUser(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token-expirado");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extractUsername("token-expirado")).thenReturn("ana.lopez");
        when(userDetailsService.loadUserByUsername("ana.lopez")).thenReturn(user);
        when(jwtService.isTokenValid("token-expirado", user)).thenReturn(false);

        filter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    private User buildUser(boolean enabled) {
        return User.builder()
                .id(1L).name("Ana Lopez").username("ana.lopez").email("ana@example.com")
                .password("hashed").role(Role.USER).enabled(enabled).build();
    }
}
