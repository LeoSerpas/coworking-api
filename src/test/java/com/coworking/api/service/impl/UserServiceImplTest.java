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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios de UserServiceImpl: registro (con duplicados) y la
 * cascada de cancelacion de reservas al deshabilitar un usuario. Todas
 * las dependencias (repositorio, encoder, ReservationService) van
 * mockeadas - no arranca contexto de Spring ni requiere base de datos.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private UserServiceImpl userService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest("Ana Lopez", "ana.lopez", "ana@example.com", "Password1");
    }

    @Test
    void register_conDatosValidos_creaUsuarioConRolUserYPasswordCodificado() {
        when(userRepository.existsByUsername("ana.lopez")).thenReturn(false);
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password1")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User created = userService.register(registerRequest);

        assertThat(created.getUsername()).isEqualTo("ana.lopez");
        assertThat(created.getPassword()).isEqualTo("hashed-password");
        assertThat(created.getRole()).isEqualTo(Role.USER);
        assertThat(created.isEnabled()).isTrue();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void register_conUsernameDuplicado_lanzaDuplicateResourceException() {
        when(userRepository.existsByUsername("ana.lopez")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("ana.lopez");

        verify(userRepository, never()).save(any());
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void register_conEmailDuplicado_lanzaDuplicateResourceException() {
        when(userRepository.existsByUsername("ana.lopez")).thenReturn(false);
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("ana@example.com");

        verify(userRepository, never()).save(any());
    }

    @Test
    void findById_conIdExistente_devuelveUsuario() {
        User user = buildUser(1L, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User found = userService.findById(1L);

        assertThat(found).isEqualTo(user);
    }

    @Test
    void findById_conIdInexistente_lanzaResourceNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_actualizaNombreYEmail() {
        User user = buildUser(1L, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateUserRequest request = new UpdateUserRequest("Nuevo Nombre", "nuevo@example.com");
        User updated = userService.update(1L, request);

        assertThat(updated.getName()).isEqualTo("Nuevo Nombre");
        assertThat(updated.getEmail()).isEqualTo("nuevo@example.com");
    }

    @Test
    void setEnabled_deshabilitarUsuario_disparaCancelacionEnCascadaDeSusReservas() {
        User user = buildUser(1L, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.setEnabled(1L, false);

        assertThat(result.isEnabled()).isFalse();
        verify(reservationService).cancelAllActiveForUser(1L);
    }

    @Test
    void setEnabled_habilitarUsuario_noDisparaCancelacionEnCascada() {
        User user = buildUser(1L, false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.setEnabled(1L, true);

        assertThat(result.isEnabled()).isTrue();
        verify(reservationService, never()).cancelAllActiveForUser(anyLong());
    }

    @Test
    void delete_usuarioSinReservas_seEliminaFisicamente() {
        User user = buildUser(1L, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reservationService.existsForUser(1L)).thenReturn(false);

        userService.delete(1L);

        verify(userRepository).delete(user);
    }

    @Test
    void delete_usuarioConReservasAsociadas_lanzaResourceInUseException() {
        User user = buildUser(1L, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reservationService.existsForUser(1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.delete(1L))
                .isInstanceOf(ResourceInUseException.class);

        verify(userRepository, never()).delete(any(User.class));
    }

    private User buildUser(Long id, boolean enabled) {
        return User.builder()
                .id(id)
                .name("Usuario Test")
                .username("usuario.test")
                .email("usuario.test@example.com")
                .password("hashed")
                .role(Role.USER)
                .enabled(enabled)
                .build();
    }
}
