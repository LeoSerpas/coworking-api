package com.coworking.api.mapper;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Role;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.domain.User;
import com.coworking.api.dto.response.ReservationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba directa de la implementacion generada por MapStruct
 * (ReservationMapperImpl), incluyendo los metodos auxiliares que
 * "aplanan" el id/nombre de Space y el id/username de User dentro del
 * mismo ReservationResponse.
 */
class ReservationMapperTest {

    private final ReservationMapper mapper = new ReservationMapperImpl();

    @Test
    void toResponse_aplanaLosCamposDeSpaceYUserEnElDto() {
        Space space = Space.builder()
                .id(10L).name("Sala Ceiba").type(SpaceType.SALA_REUNIONES).capacity(8)
                .location("Piso 1").hourlyRate(new BigDecimal("10.00")).active(true).build();
        User user = User.builder()
                .id(20L).name("Ana Lopez").username("ana.lopez").email("ana@example.com")
                .password("hashed").role(Role.USER).enabled(true).build();
        LocalDateTime start = LocalDateTime.of(2026, 8, 1, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 8, 1, 11, 0);
        LocalDateTime createdAt = LocalDateTime.of(2026, 7, 20, 8, 0);
        Reservation reservation = Reservation.builder()
                .id(100L).space(space).user(user)
                .startTime(start).endTime(end)
                .status(ReservationStatus.CONFIRMED)
                .totalCost(new BigDecimal("20.00"))
                .createdAt(createdAt)
                .build();

        ReservationResponse response = mapper.toResponse(reservation);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.spaceId()).isEqualTo(10L);
        assertThat(response.spaceName()).isEqualTo("Sala Ceiba");
        assertThat(response.userId()).isEqualTo(20L);
        assertThat(response.username()).isEqualTo("ana.lopez");
        assertThat(response.startTime()).isEqualTo(start);
        assertThat(response.endTime()).isEqualTo(end);
        assertThat(response.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(response.totalCost()).isEqualByComparingTo("20.00");
        assertThat(response.createdAt()).isEqualTo(createdAt);
    }

    @Test
    void toResponse_conReservaNula_devuelveNull() {
        assertThat(mapper.toResponse(null)).isNull();
    }

    @Test
    void toResponse_conSpaceYUserNulos_dejaEsosCamposEnNull() {
        Reservation reservation = Reservation.builder()
                .id(100L)
                .status(ReservationStatus.PENDING)
                .totalCost(BigDecimal.TEN)
                .build();

        ReservationResponse response = mapper.toResponse(reservation);

        assertThat(response.spaceId()).isNull();
        assertThat(response.spaceName()).isNull();
        assertThat(response.userId()).isNull();
        assertThat(response.username()).isNull();
    }
}
