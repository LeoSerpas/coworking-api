package com.coworking.api.service.impl;

import com.coworking.api.domain.Reservation;
import com.coworking.api.domain.Space;
import com.coworking.api.dto.response.OccupancyReportEntry;
import com.coworking.api.repository.ReservationRepository;
import com.coworking.api.repository.SpaceRepository;
import com.coworking.api.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.cache.annotation.Cacheable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final SpaceRepository spaceRepository;
    private final ReservationRepository reservationRepository;

    @Override
    @Cacheable(value = "occupancyReport", key = "#startDate + '_' + #endDate")
    public List<OccupancyReportEntry> occupancyReport(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin");
        }

        // Rango en LocalDateTime: [rangeStart, rangeEnd) - medianoche del
        // primer dia hasta medianoche del dia SIGUIENTE al ultimo, para
        // que endDate quede incluido completo (no solo hasta las 00:00).
        LocalDateTime rangeStart = startDate.atStartOfDay();
        LocalDateTime rangeEnd = endDate.plusDays(1).atStartOfDay();

        ZoneId zoneId = ZoneId.systemDefault();
        BigDecimal availableHours = BigDecimal.valueOf(Duration.between(rangeStart.atZone(zoneId), rangeEnd.atZone(zoneId)).toHours());

        List<Reservation> overlapping =
                reservationRepository.findConfirmedOrCompletedOverlapping(rangeStart, rangeEnd);

        // Agrupa las horas reservadas (ya recortadas al rango) por espacio.
        Map<Long, BigDecimal> reservedHoursBySpace = overlapping.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getSpace().getId(),
                        Collectors.reducing(BigDecimal.ZERO,
                                r -> clippedHours(r, rangeStart, rangeEnd),
                                (a, b) -> a.add(b))));

        List<Space> allSpaces = spaceRepository.findAll();

        return allSpaces.stream()
                .map(space -> buildEntry(space, reservedHoursBySpace, availableHours))
                .toList();
    }

    private OccupancyReportEntry buildEntry(Space space, Map<Long, BigDecimal> reservedHoursBySpace,
                                             BigDecimal availableHours) {
        BigDecimal reservedHours = reservedHoursBySpace.getOrDefault(space.getId(), BigDecimal.ZERO);
        BigDecimal percentage = reservedHours
                .divide(availableHours, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        return new OccupancyReportEntry(
                space.getId(),
                space.getName(),
                reservedHours.setScale(2, RoundingMode.HALF_UP),
                availableHours,
                percentage
        );
    }

    /**
     * "Recorta" la reserva al rango del reporte: si empezo antes del
     * rango, o termina despues, solo cuenta la parte que cae DENTRO del
     * rango solicitado - no la duracion completa de la reserva.
     */
    private BigDecimal clippedHours(Reservation reservation, LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        LocalDateTime clippedStart = reservation.getStartTime().isBefore(rangeStart)
                ? rangeStart : reservation.getStartTime();
        LocalDateTime clippedEnd = reservation.getEndTime().isAfter(rangeEnd)
                ? rangeEnd : reservation.getEndTime();

        ZoneId zoneId = ZoneId.systemDefault();
        long minutes = Duration.between(clippedStart.atZone(zoneId), clippedEnd.atZone(zoneId)).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
    }
}