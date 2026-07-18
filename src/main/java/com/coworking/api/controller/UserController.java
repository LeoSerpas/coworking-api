package com.coworking.api.controller;

import com.coworking.api.domain.User;
import com.coworking.api.dto.request.UpdateUserRequest;
import com.coworking.api.dto.response.UserResponse;
import com.coworking.api.mapper.UserMapper;
import com.coworking.api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Todos los endpoints de este controller requieren rol ADMIN. Se declara
 * UNA vez a nivel de clase (@PreAuthorize sobre la clase completa) en
 * vez de repetirlo en cada metodo, ya que el enunciado pide que TODO
 * este CRUD sea exclusivo de administradores.
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Administracion de usuarios (solo ADMIN)")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @Operation(summary = "Listar todos los usuarios")
    @GetMapping
    public ResponseEntity<List<UserResponse>> findAll() {
        List<UserResponse> response = userService.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Ver un usuario por id")
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> findById(@PathVariable Long id) {
        User user = userService.findById(id);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }

    @Operation(summary = "Actualizar nombre y email de un usuario")
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody UpdateUserRequest request) {
        User user = userService.update(id, request);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }

    @Operation(summary = "Habilitar un usuario")
    @PatchMapping("/{id}/enable")
    public ResponseEntity<UserResponse> enable(@PathVariable Long id) {
        User user = userService.setEnabled(id, true);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }

    @Operation(summary = "Deshabilitar un usuario")
    @PatchMapping("/{id}/disable")
    public ResponseEntity<UserResponse> disable(@PathVariable Long id) {
        User user = userService.setEnabled(id, false);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }

    @Operation(summary = "Eliminar un usuario")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}