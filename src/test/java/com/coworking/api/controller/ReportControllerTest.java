package com.coworking.api.controller;

import com.coworking.api.config.ClockConfig;
import com.coworking.api.config.SecurityConfig;
import com.coworking.api.dto.response.OccupancyReportEntry;
import com.coworking.api.security.JwtAuthenticationFilter;
import com.coworking.api.security.JwtService;
import com.coworking.api.security.RestAccessDeniedHandler;
import com.coworking.api.security.RestAuthenticationEntryPoint;
import com.coworking.api.service.ReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ReportController es ADMIN-only en todos sus endpoints (reporte
 * operativo/gerencial).
 */
@WebMvcTest(ReportController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ClockConfig.class})
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void occupancyReport_comoAdmin_devuelve200() throws Exception {
        OccupancyReportEntry entry = new OccupancyReportEntry(
                1L, "Sala Ceiba", new BigDecimal("2.00"), new BigDecimal("24"), new BigDecimal("8.33"));
        when(reportService.occupancyReport(any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of(entry));

        mockMvc.perform(get("/reports/occupancy")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spaceName").value("Sala Ceiba"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void occupancyReport_comoUsuarioNormal_devuelve403() throws Exception {
        mockMvc.perform(get("/reports/occupancy")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-01"))
                .andExpect(status().isForbidden());
    }

    @Test
    void occupancyReport_sinAutenticar_devuelve401() throws Exception {
        mockMvc.perform(get("/reports/occupancy")
                        .param("startDate", "2026-07-01")
                        .param("endDate", "2026-07-01"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void occupancyReport_conFechaInicioPosteriorAFin_devuelve400() throws Exception {
        when(reportService.occupancyReport(any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new IllegalArgumentException("La fecha de inicio no puede ser posterior a la fecha de fin"));

        mockMvc.perform(get("/reports/occupancy")
                        .param("startDate", "2026-07-05")
                        .param("endDate", "2026-07-01"))
                .andExpect(status().isBadRequest());
    }
}
