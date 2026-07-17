package com.coworking.api.service.impl;

import com.coworking.api.domain.User;
import com.coworking.api.dto.request.LoginRequest;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.response.AuthResponse;
import com.coworking.api.mapper.UserMapper;
import com.coworking.api.security.JwtService;
import com.coworking.api.service.AuthService;
import com.coworking.api.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    @Override
    public AuthResponse register(RegisterRequest request) {
        User user = userService.register(request);
        String token = jwtService.generateToken(user);
        return buildAuthResponse(user, token);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        // Delega en el AuthenticationManager de Spring Security: internamente
        // usa el DaoAuthenticationProvider que configuramos en el Paso 3,
        // que compara el password recibido contra el hash guardado usando
        // el PasswordEncoder. Si no coincide, lanza BadCredentialsException
        // (la captura el GlobalExceptionHandler -> 401).
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        // El "principal" autenticado es nuestra propia entidad User, ya
        // que CustomUserDetailsService (Paso 3) la devuelve directamente.
        User user = (User) authentication.getPrincipal();
        String token = jwtService.generateToken(user);
        return buildAuthResponse(user, token);
    }

    private AuthResponse buildAuthResponse(User user, String token) {
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                userMapper.toResponse(user)
        );
    }
}