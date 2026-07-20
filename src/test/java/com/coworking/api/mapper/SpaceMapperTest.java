package com.coworking.api.mapper;

import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.dto.response.SpaceResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba directa de la implementacion generada por MapStruct
 * (SpaceMapperImpl), sin dependencias externas.
 */
class SpaceMapperTest {

    private final SpaceMapper mapper = new SpaceMapperImpl();

    @Test
    void toResponse_copiaTodosLosCamposDelEspacio() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 7, 1, 9, 0);
        Space space = Space.builder()
                .id(10L)
                .name("Sala Ceiba")
                .type(SpaceType.OFICINA_PRIVADA)
                .capacity(4)
                .location("Piso 2")
                .hourlyRate(new BigDecimal("18.50"))
                .active(false)
                .createdAt(createdAt)
                .build();

        SpaceResponse response = mapper.toResponse(space);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Sala Ceiba");
        assertThat(response.type()).isEqualTo(SpaceType.OFICINA_PRIVADA);
        assertThat(response.capacity()).isEqualTo(4);
        assertThat(response.location()).isEqualTo("Piso 2");
        assertThat(response.hourlyRate()).isEqualByComparingTo("18.50");
        assertThat(response.active()).isFalse();
        assertThat(response.createdAt()).isEqualTo(createdAt);
    }

    @Test
    void toResponse_conEspacioNulo_devuelveNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }
}
