package com.coworking.api.service.impl;

import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.dto.request.SpaceRequest;
import com.coworking.api.exception.DuplicateResourceException;
import com.coworking.api.exception.ResourceInUseException;
import com.coworking.api.exception.ResourceNotFoundException;
import com.coworking.api.repository.SpaceRepository;
import com.coworking.api.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitarios de SpaceServiceImpl: duplicados por name+location y el
 * bloqueo de borrado fisico cuando el espacio tiene reservas asociadas.
 * Dependencias mockeadas, sin Spring ni base de datos.
 */
@ExtendWith(MockitoExtension.class)
class SpaceServiceImplTest {

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private SpaceServiceImpl spaceService;

    private SpaceRequest spaceRequest;

    @BeforeEach
    void setUp() {
        spaceRequest = new SpaceRequest("Sala Ceiba", SpaceType.SALA_REUNIONES, 8, "Piso 1", new BigDecimal("15.00"));
    }

    @Test
    void create_conNombreYUbicacionUnicos_creaElEspacio() {
        when(spaceRepository.existsByNameAndLocation("Sala Ceiba", "Piso 1")).thenReturn(false);
        when(spaceRepository.save(any(Space.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Space created = spaceService.create(spaceRequest);

        assertThat(created.getName()).isEqualTo("Sala Ceiba");
        assertThat(created.isActive()).isTrue();
        assertThat(created.getHourlyRate()).isEqualByComparingTo("15.00");
    }

    @Test
    void create_conMismoNombreYUbicacion_lanzaDuplicateResourceException() {
        when(spaceRepository.existsByNameAndLocation("Sala Ceiba", "Piso 1")).thenReturn(true);

        assertThatThrownBy(() -> spaceService.create(spaceRequest))
                .isInstanceOf(DuplicateResourceException.class);

        verify(spaceRepository, never()).save(any());
    }

    @Test
    void create_conMismoNombreEnUbicacionDistinta_noLanzaExcepcion() {
        when(spaceRepository.existsByNameAndLocation("Sala Ceiba", "Piso 1")).thenReturn(false);
        when(spaceRepository.save(any(Space.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Space created = spaceService.create(spaceRequest);

        assertThat(created).isNotNull();
    }

    @Test
    void findById_conIdInexistente_lanzaResourceNotFoundException() {
        when(spaceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> spaceService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_conNombreYUbicacionDuplicadosEnOtroEspacio_lanzaDuplicateResourceException() {
        Space existing = buildSpace(1L, "Sala Ceiba", "Piso 1");
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(spaceRepository.existsByNameAndLocationAndIdNot("Sala Ceiba", "Piso 1", 1L)).thenReturn(true);

        assertThatThrownBy(() -> spaceService.update(1L, spaceRequest))
                .isInstanceOf(DuplicateResourceException.class);

        verify(spaceRepository, never()).save(any());
    }

    @Test
    void update_conDatosValidos_actualizaCamposDelEspacio() {
        Space existing = buildSpace(1L, "Nombre Viejo", "Ubicacion Vieja");
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(spaceRepository.existsByNameAndLocationAndIdNot("Sala Ceiba", "Piso 1", 1L)).thenReturn(false);
        when(spaceRepository.save(any(Space.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Space updated = spaceService.update(1L, spaceRequest);

        assertThat(updated.getName()).isEqualTo("Sala Ceiba");
        assertThat(updated.getLocation()).isEqualTo("Piso 1");
    }

    @Test
    void setActive_cambiaElEstadoActivo() {
        Space existing = buildSpace(1L, "Sala Ceiba", "Piso 1");
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(spaceRepository.save(any(Space.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Space result = spaceService.setActive(1L, false);

        assertThat(result.isActive()).isFalse();
    }

    @Test
    void delete_espacioSinReservas_seEliminaFisicamente() {
        Space existing = buildSpace(1L, "Sala Ceiba", "Piso 1");
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationService.existsForSpace(1L)).thenReturn(false);

        spaceService.delete(1L);

        verify(spaceRepository).delete(existing);
    }

    @Test
    void delete_espacioConReservasAsociadas_lanzaResourceInUseException() {
        Space existing = buildSpace(1L, "Sala Ceiba", "Piso 1");
        when(spaceRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(reservationService.existsForSpace(1L)).thenReturn(true);

        assertThatThrownBy(() -> spaceService.delete(1L))
                .isInstanceOf(ResourceInUseException.class);

        verify(spaceRepository, never()).delete(any(Space.class));
    }

    private Space buildSpace(Long id, String name, String location) {
        return Space.builder()
                .id(id)
                .name(name)
                .type(SpaceType.SALA_REUNIONES)
                .capacity(8)
                .location(location)
                .hourlyRate(new BigDecimal("15.00"))
                .active(true)
                .build();
    }
}
