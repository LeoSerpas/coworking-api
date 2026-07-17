package com.coworking.api.service;

import com.coworking.api.dto.request.LoginRequest;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}