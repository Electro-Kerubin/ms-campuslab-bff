package org.campuslab.bff.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.campuslab.bff.client.ReportClient;
import org.campuslab.bff.dto.CycleTimeDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GET /api/report/cycle-time: el KPI de tiempo de ciclo que ms-report calcula con el tópico Kafka audit.timeline,
 * visto desde el frontend (BFF completo, cliente de ms-report mockeado).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReportApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;
    @MockBean
    private ReportClient reportClient;

    @Test
    void cualquierUsuarioAutenticadoVeElTiempoDeCicloDeLosUltimos7Dias() throws Exception {
        when(reportClient.getCycleTime("last7d", null, null)).thenReturn(ResponseEntity.ok(
                new CycleTimeDTO(7, 12, 2, 5, 87.5, 240.0)));

        mockMvc.perform(get("/api/report/cycle-time").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ESTUDIANTE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(7))
                .andExpect(jsonPath("$.returned").value(12))
                .andExpect(jsonPath("$.cancelled").value(2))
                .andExpect(jsonPath("$.inProgress").value(5))
                .andExpect(jsonPath("$.avgCycleMinutes").value(87.5))
                .andExpect(jsonPath("$.maxCycleMinutes").value(240.0));
        verify(reportClient).getCycleTime("last7d", null, null);
    }

    @Test
    void sinDevolucionesElPromedioViajaNulo() throws Exception {
        when(reportClient.getCycleTime("last7d", null, null)).thenReturn(ResponseEntity.ok(CycleTimeDTO.empty(7)));

        mockMvc.perform(get("/api/report/cycle-time").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returned").value(0))
                .andExpect(jsonPath("$.avgCycleMinutes").doesNotExist());
    }

    @Test
    void siMsReportNoRespondeSeEntregaUnResumenVacioYNoUnError() throws Exception {
        when(reportClient.getCycleTime("last7d", null, null)).thenThrow(new RuntimeException("ms-report caído"));

        mockMvc.perform(get("/api/report/cycle-time").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returned").value(0))
                .andExpect(jsonPath("$.inProgress").value(0))
                .andExpect(jsonPath("$.avgCycleMinutes").doesNotExist());
    }

    @Test
    void sinTokenSeResponde401() throws Exception {
        mockMvc.perform(get("/api/report/cycle-time")).andExpect(status().isUnauthorized());
    }

    @Test
    void conRangoDeFechasSeLoPasaAMsReport() throws Exception {
        when(reportClient.getCycleTime("last7d", "2026-12-01", "2026-12-07")).thenReturn(ResponseEntity.ok(
                new CycleTimeDTO(7, 3, 1, 0, 60.0, 90.0)));
        when(reportClient.getHourlyMetrics("last24h", "2026-12-01", "2026-12-07")).thenReturn(ResponseEntity.ok(List.of()));
        when(reportClient.getTopResources("last7d", "2026-12-01", "2026-12-07")).thenReturn(ResponseEntity.ok(List.of()));

        mockMvc.perform(get("/api/report/cycle-time").param("from", "2026-12-01").param("to", "2026-12-07").with(jwt()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.returned").value(3));
        mockMvc.perform(get("/api/report/kpis").param("from", "2026-12-01").param("to", "2026-12-07").with(jwt()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/report/top-resources").param("from", "2026-12-01").param("to", "2026-12-07").with(jwt()))
                .andExpect(status().isOk());

        verify(reportClient).getCycleTime("last7d", "2026-12-01", "2026-12-07");
        verify(reportClient).getHourlyMetrics("last24h", "2026-12-01", "2026-12-07");
        verify(reportClient).getTopResources("last7d", "2026-12-01", "2026-12-07");
    }

    @Test
    void elCicloPorHoraViajaComoNumeroYNoComoTexto() throws Exception {
        org.campuslab.bff.dto.BookingHourlyMetricDTO m = new org.campuslab.bff.dto.BookingHourlyMetricDTO();
        m.setLabId(1L);
        m.setBucketHour("2026-12-02T12:00:00Z");
        m.setBookingsCount(0);
        m.setAvgCycleMinutes(826.30);
        when(reportClient.getHourlyMetrics("last24h", null, null)).thenReturn(ResponseEntity.ok(List.of(m)));

        mockMvc.perform(get("/api/report/kpis").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].avgCycleMinutes").value(826.30))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"avgCycleMinutes\":826.3")));
    }

    @Test
    void unRangoInvalidoEs400SinLlamarAMsReport() throws Exception {
        mockMvc.perform(get("/api/report/kpis").param("from", "2026-12-08").param("to", "2026-12-01").with(jwt()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/report/top-resources").param("from", "2026-12-01").with(jwt()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/report/cycle-time").param("from", "2025-01-01").param("to", "2026-12-01").with(jwt()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(reportClient);
    }
}
