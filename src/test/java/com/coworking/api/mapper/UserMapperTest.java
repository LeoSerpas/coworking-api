package com.coworking.api.mapper;

import com.coworking.api.domain.Role;
import com.coworking.api.domain.User;
import com.coworking.api.dto.response.UserResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba directa de la implementacion generada por MapStruct
 * (UserMapperImpl, en target/generated-sources/annotations): sin
 * dependencias externas, no requiere mocks ni contexto de Spring.
 */
class UserMapperTest {

    private final UserMapper mapper = new UserMapperImpl();

    @Test
    void toResponse_copiaTodosLosCamposDelUsuario() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 7, 1, 10, 0);
        User user = User.builder()
                .id(1L)
                .name("Ana Lopez")
                .username("ana.lopez")
                .email("ana@example.com")
                .password("hashed-password")
                .role(Role.ADMIN)
                .enabled(false)
                .createdAt(createdAt)
                .build();

        UserResponse response = mapper.toResponse(user);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana Lopez");
        assertThat(response.username()).isEqualTo("ana.lopez");
        assertThat(response.email()).isEqualTo("ana@example.com");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
        assertThat(response.enabled()).isFalse();
        assertThat(response.createdAt()).isEqualTo(createdAt);
        // El password NUNCA se expone en el DTO de respuesta.
        assertThat(response.toString()).doesNotContain("hashed-password");
    }

    @Test
    void toResponse_conUsuarioNulo_devuelveNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }
}
