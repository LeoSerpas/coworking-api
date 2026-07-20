package com.coworking.api.service.impl;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.ReservationStatus;
import com.coworking.api.domain.Space;
import com.coworking.api.domain.SpaceType;
import com.coworking.api.dto.response.OccupancyReportEntry;
import com.coworking.api.repository.ReservationRepository;
import com.coworking.api.repository.SpaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de ReportServiceImpl: calculo del porcentaje de
 * ocupacion por espacio y el recorte ("clipping") de reservas que
 * empiezan antes o terminan despues del rango solicitado. Repositorios
 * mockeados, sin Spring (el @Cacheable no aplica fuera de un contexto de
 * Spring, asi que no interfiere con este test).
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private ReportServiceImpl reportService;

    // No se usa @InjectMocks: se instancia explicitamente en cada test
    // (via este helper) despues de que Mockito ya inicializo los mocks,
    // para mantener el mismo patron simple usado en los demas tests.
    private ReportServiceImpl reportService() {
        return new ReportServiceImpl(spaceRepository, reservationRepository);
    }

    @Test
    void occupancyReport_conFechaInicioPosteriorAFin_lanzaIllegalArgumentException() {
        reportService = reportService();
        LocalDate start = LocalDate.of(2026, 7, 5);
        LocalDate end = LocalDate.of(2026, 7, 1);

        assertThatThrownBy(() -> reportService.occupancyReport(start, end))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(spaceRepository, reservationRepository);
    }

    @Test
    void occupancyReport_espacioSinReservas_devuelveOcupacionCero() {
        reportService = reportService();
        LocalDate day = LocalDate.of(2026, 7, 1);
        Space space = buildSpace(1L, "Sala Ceiba");

        when(spaceRepository.findAll()).thenReturn(List.of(space));
        when(reservationRepository.findConfirmedOrCompletedOverlapping(any(), any())).thenReturn(List.of());

        List<OccupancyReportEntry> report = reportService.occupancyReport(day, day);

        assertThat(report).hasSize(1);
        OccupancyReportEntry entry = report.get(0);
        assertThat(entry.spaceId()).isEqualTo(1L);
        assertThat(entry.reservedHours()).isEqualByComparingTo("0.00");
        assertThat(entry.availableHours()).isEqualByComparingTo("24");
        assertThat(entry.occupancyPercentage()).isEqualByComparingTo("0.00");
    }

    @Test
    void occupancyReport_conReservaCompletamenteDentroDelRango_calculaPorcentajeCorrectamente() {
        reportService = reportService();
        LocalDate day = LocalDate.of(2026, 7, 1);
        Space space = buildSpace(1L, "Sala Ceiba");

        Reservation reservation = Reservation.builder()
                .space(space)
                .status(ReservationStatus.CONFIRMED)
                .startTime(LocalDateTime.of(2026, 7, 1, 8, 0))
                .endTime(LocalDateTime.of(2026, 7, 1, 10, 0)) // 2 horas
                .totalCost(new BigDecimal("20.00"))
                .build();

        when(spaceRepository.findAll()).thenReturn(List.of(space));
        when(reservationRepository.findConfirmedOrCompletedOverlapping(any(), any()))
                .thenReturn(List.of(reservation));

        List<OccupancyReportEntry> report = reportService.occupancyReport(day, day);

        OccupancyReportEntry entry = report.get(0);
        // 2 horas reservadas de 24 disponibles = 8.33%
        assertThat(entry.reservedHours()).isEqualByComparingTo("2.00");
        assertThat(entry.occupancyPercentage()).isEqualByComparingTo("8.33");
    }

    @Test
    void occupancyReport_conReservaQueEmpiezaAntesDelRango_recortaHorasAlInicioDelRango() {
        reportService = reportService();
        LocalDate day = LocalDate.of(2026, 7, 1);
        Space space = buildSpace(3L, "Oficina 3");

        // Empieza el dia anterior a las 22:00 y termina el dia del rango a las 02:00:
        // solo cuentan las 2 horas dentro del rango (00:00 - 02:00).
        Reservation reservation = Reservation.builder()
                .space(space)
                .status(ReservationStatus.CONFIRMED)
                .startTime(LocalDateTime.of(2026, 6, 30, 22, 0))
                .endTime(LocalDateTime.of(2026, 7, 1, 2, 0))
                .totalCost(new BigDecimal("20.00"))
                .build();

        when(spaceRepository.findAll()).thenReturn(List.of(space));
        when(reservationRepository.findConfirmedOrCompletedOverlapping(any(), any()))
                .thenReturn(List.of(reservation));

        List<OccupancyReportEntry> report = reportService.occupancyReport(day, day);

        assertThat(report.get(0).reservedHours()).isEqualByComparingTo("2.00");
    }

    @Test
    void occupancyReport_conReservaQueTerminaDespuesDelRango_recortaHorasAlFinDelRango() {
        reportService = reportService();
        LocalDate day = LocalDate.of(2026, 7, 1);
        Space space = buildSpace(4L, "Oficina 4");

        // Empieza dentro del rango a las 23:00 y termina el dia siguiente a
        // las 03:00: solo cuenta 1 hora dentro del rango (23:00 - 00:00).
        Reservation reservation = Reservation.builder()
                .space(space)
                .status(ReservationStatus.COMPLETED)
                .startTime(LocalDateTime.of(2026, 7, 1, 23, 0))
                .endTime(LocalDateTime.of(2026, 7, 2, 3, 0))
                .totalCost(new BigDecimal("20.00"))
                .build();

        when(spaceRepository.findAll()).thenReturn(List.of(space));
        when(reservationRepository.findConfirmedOrCompletedOverlapping(any(), any()))
                .thenReturn(List.of(reservation));

        List<OccupancyReportEntry> report = reportService.occupancyReport(day, day);

        assertThat(report.get(0).reservedHours()).isEqualByComparingTo("1.00");
    }

    @Test
    void occupancyReport_sumaLasHorasDeVariasReservasDelMismoEspacio() {
        reportService = reportService();
        LocalDate day = LocalDate.of(2026, 7, 1);
        Space space = buildSpace(5L, "Oficina 5");

        Reservation r1 = Reservation.builder()
                .space(space).status(ReservationStatus.CONFIRMED)
                .startTime(LocalDateTime.of(2026, 7, 1, 8, 0))
                .endTime(LocalDateTime.of(2026, 7, 1, 10, 0)) // 2h
                .totalCost(new BigDecimal("20.00"))
                .build();
        Reservation r2 = Reservation.builder()
                .space(space).status(ReservationStatus.COMPLETED)
                .startTime(LocalDateTime.of(2026, 7, 1, 14, 0))
                .endTime(LocalDateTime.of(2026, 7, 1, 15, 0)) // 1h
                .totalCost(new BigDecimal("10.00"))
                .build();

        when(spaceRepository.findAll()).thenReturn(List.of(space));
        when(reservationRepository.findConfirmedOrCompletedOverlapping(any(), any()))
                .thenReturn(List.of(r1, r2));

        List<OccupancyReportEntry> report = reportService.occupancyReport(day, day);

        assertThat(report.get(0).reservedHours()).isEqualByComparingTo("3.00");
    }

    private Space buildSpace(Long id, String name) {
        return Space.builder()
                .id(id)
                .name(name)
                .type(SpaceType.OFICINA_PRIVADA)
                .capacity(4)
                .location("Piso 2")
                .hourlyRate(new BigDecimal("10.00"))
                .active(true)
                .build();
    }
}
