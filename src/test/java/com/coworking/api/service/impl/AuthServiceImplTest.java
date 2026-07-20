package com.coworking.api.service.impl;

import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.dto.request.LoginRequest;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.response.AuthResponse;
import com.coworking.api.dto.response.UserResponse;
import com.coworking.api.mapper.UserMapper;
import com.coworking.api.security.JwtService;
import com.coworking.api.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios de AuthServiceImpl: registro (delega en UserService y
 * genera JWT) y login (delega en AuthenticationManager). Todas las
 * dependencias van mockeadas, sin contexto de Spring ni base de datos.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserService userService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    private User user;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("Ana Lopez")
                .username("ana.lopez")
                .email("ana@example.com")
                .password("hashed-password")
                .role(Role.USER)
                .enabled(true)
                .build();

        userResponse = new UserResponse(1L, "Ana Lopez", "ana.lopez", "ana@example.com", Role.USER, true, null);
    }

    @Test
    void register_delegaEnUserServiceYDevuelveTokenGenerado() {
        RegisterRequest request = new RegisterRequest("Ana Lopez", "ana.lopez", "ana@example.com", "Password1");
        when(userService.register(request)).thenReturn(user);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(1800L);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        AuthResponse response = authService.register(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(1800L);
        assertThat(response.user()).isEqualTo(userResponse);
        verify(userService).register(request);
    }

    @Test
    void login_conCredencialesValidas_autenticaYDevuelveToken() {
        LoginRequest request = new LoginRequest("ana.lopez", "Password1");
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(1800L);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().username()).isEqualTo("ana.lopez");

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("ana.lopez");
        assertThat(captor.getValue().getCredentials()).isEqualTo("Password1");
    }

    @Test
    void login_conCredencialesInvalidas_propagaBadCredentialsExceptionSinGenerarToken() {
        LoginRequest request = new LoginRequest("ana.lopez", "wrong-password");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Credenciales invalidas"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        verify(jwtService, never()).generateToken(any());
        verifyNoInteractions(userMapper);
    }
}
