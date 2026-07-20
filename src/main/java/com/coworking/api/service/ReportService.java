package com.coworking.api.service;

import com.coworking.api.dto.response.OccupancyReportEntry;

import java.time.LocalDate;
import java.util.List;

public interface ReportService {

    List<OccupancyReportEntry> occupancyReport(LocalDate startDate, LocalDate endDate);
}