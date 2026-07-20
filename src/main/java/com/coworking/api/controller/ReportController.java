package com.coworking.api.controller;

import com.coworking.api.dto.response.OccupancyReportEntry;
import com.coworking.api.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Todos los endpoints de este controller son solo ADMIN (reporte
 * operativo/gerencial, no algo que un USER normal necesite consultar).
 */
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reportes", description = "Reportes operativos (solo ADMIN)")
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "Reporte de ocupacion por espacio en un rango de fechas")
    @GetMapping("/occupancy")
    public ResponseEntity<List<OccupancyReportEntry>> occupancyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<OccupancyReportEntry> report = reportService.occupancyReport(startDate, endDate);
        return ResponseEntity.ok(report);
    }
}