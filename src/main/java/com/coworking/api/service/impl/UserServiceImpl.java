package com.coworking.api.service.impl;

import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.dto.request.RegisterRequest;
import com.coworking.api.dto.request.UpdateUserRequest;
import com.coworking.api.exception.DuplicateResourceException;
import com.coworking.api.exception.ResourceInUseException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.repository.UserRepository;
import com.coworking.api.service.ReservationService;
import com.coworking.api.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @Transactional(readOnly = true) a nivel de clase: por defecto, todos
 * los metodos son de solo lectura (mas eficiente, Hibernate no reserva
 * recursos para escritura). Los metodos que SI escriben tienen su propio
 * @Transactional (sin readOnly) que sobreescribe el de la clase.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ReservationService reservationService;

    @Override
    @Transactional
    @SuppressWarnings("null")
    public User register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException(
                    "El username '" + request.username() + "' ya esta en uso");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "El email '" + request.email() + "' ya esta registrado");
        }

        User user = User.builder()
                .name(request.name())
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                // El auto-registro SIEMPRE crea usuarios con rol USER.
                // Asignar ADMIN es una operacion aparte, solo para otro
                // ADMIN (Paso 5), para que nadie se auto-asigne permisos.
                .role(Role.USER)
                .enabled(true)
                .build();

        return userRepository.save(user);
    }

    @Override
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    @SuppressWarnings("null")
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id " + id));
    }

    @Override
    @Transactional
    public User update(Long id, UpdateUserRequest request) {
        User user = findById(id);
        user.setName(request.name());
        user.setEmail(request.email());
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User setEnabled(Long id, boolean enabled) {
        User user = findById(id);
        user.setEnabled(enabled);
        User saved = userRepository.save(user);

        if (!enabled) {
            // Cancelacion en cascada: un usuario deshabilitado no deberia
            // conservar reservas activas (PENDING/CONFIRMED) ocupando
            // horarios que ya nunca va a poder confirmar o usar. Se
            // liberan de inmediato para que otros puedan reservarlos.
            reservationService.cancelAllActiveForUser(id);
        }

        return saved;
    }

    @Override
    @Transactional
    @SuppressWarnings("null")
    public void delete(Long id) {
        User user = findById(id);

        if (reservationService.existsForUser(id)) {
            throw new ResourceInUseException(
                    "No se puede eliminar el usuario '" + user.getUsername() + "' porque tiene reservas asociadas "
                            + "(incluyendo historicas). Considera deshabilitarlo en su lugar "
                            + "(PATCH /users/" + id + "/disable).");
        }

        userRepository.delete(user);
    }
}