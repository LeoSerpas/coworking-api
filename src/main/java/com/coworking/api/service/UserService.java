package com.coworking.api.service;

import com.coworking.api.domain.User;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.request.UpdateUserRequest;

import java.util.List;

public interface UserService {

    User register(RegisterRequest request);

    List<User> findAll();

    User findById(Long id);

    User update(Long id, UpdateUserRequest request);

    User setEnabled(Long id, boolean enabled);

    void delete(Long id);
}