package org.campuslab.bff.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.campuslab.bff.client.ReportClient;
import org.campuslab.bff.dto.BookingHourlyMetricDTO;
import org.campuslab.bff.dto.CycleTimeDTO;
import org.campuslab.bff.dto.ResourceUsageMetricDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Servicio de orquestación para reportería (proxy delgado sobre ms-report).
 */
@Service
public class ReportService {

    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);

    @Autowired
    private ReportClient reportClient;

    @CircuitBreaker(name = "reportService", fallbackMethod = "getHourlyMetricsFallback")
    public List<BookingHourlyMetricDTO> getHourlyMetrics() {
        return getHourlyMetrics(null, null);
    }

    /** Reservas por hora en el rango [from, to] (días completos). Sin rango: últimas 24 h. */
    @CircuitBreaker(name = "reportService", fallbackMethod = "getHourlyMetricsFallback")
    public List<BookingHourlyMetricDTO> getHourlyMetrics(LocalDate from, LocalDate to) {
        ResponseEntity<List<BookingHourlyMetricDTO>> response = reportClient.getHourlyMetrics("last24h", iso(from), iso(to));
        List<BookingHourlyMetricDTO> metrics = response.getBody();
        logger.info("Métricas horarias obtenidas: {}", metrics != null ? metrics.size() : 0);
        return metrics != null ? metrics : List.of();
    }

    @CircuitBreaker(name = "reportService", fallbackMethod = "getTopResourcesFallback")
    public List<ResourceUsageMetricDTO> getTopResources() {
        return getTopResources(null, null);
    }

    /** Uso de recursos en el rango [from, to] (días completos). Sin rango: últimos 7 días. */
    @CircuitBreaker(name = "reportService", fallbackMethod = "getTopResourcesFallback")
    public List<ResourceUsageMetricDTO> getTopResources(LocalDate from, LocalDate to) {
        ResponseEntity<List<ResourceUsageMetricDTO>> response = reportClient.getTopResources("last7d", iso(from), iso(to));
        List<ResourceUsageMetricDTO> metrics = response.getBody();
        logger.info("Métricas de uso de recursos obtenidas: {}", metrics != null ? metrics.size() : 0);
        return metrics != null ? metrics : List.of();
    }

    /**
     * Tiempo de ciclo de los últimos 7 días. Si ms-report no responde devuelve un resumen vacío en vez de un error: es un
     * KPI complementario y la pantalla de Reportería debe seguir funcionando. (Se maneja con try/catch y no con
     * @CircuitBreaker porque las anotaciones de resilience4j no están activas en este BFF.)
     */
    public CycleTimeDTO getCycleTime() {
        return getCycleTime(null, null);
    }

    /** Tiempo de ciclo en el rango [from, to] (días completos). Sin rango: últimos 7 días. */
    public CycleTimeDTO getCycleTime(LocalDate from, LocalDate to) {
        int days = from != null && to != null ? (int) ChronoUnit.DAYS.between(from, to) + 1 : 7;
        try {
            ResponseEntity<CycleTimeDTO> response = reportClient.getCycleTime("last7d", iso(from), iso(to));
            CycleTimeDTO cycleTime = response.getBody();
            logger.info("Tiempo de ciclo obtenido: {} reservas devueltas", cycleTime != null ? cycleTime.returned() : 0);
            return cycleTime != null ? cycleTime : CycleTimeDTO.empty(days);
        } catch (Exception ex) {
            logger.error("Error al obtener el tiempo de ciclo de ms-report", ex);
            return CycleTimeDTO.empty(days);
        }
    }

    private static String iso(LocalDate date) {
        return date != null ? date.toString() : null;
    }

    public List<BookingHourlyMetricDTO> getHourlyMetricsFallback(LocalDate from, LocalDate to, Exception ex) {
        return getHourlyMetricsFallback(ex);
    }

    public List<ResourceUsageMetricDTO> getTopResourcesFallback(LocalDate from, LocalDate to, Exception ex) {
        return getTopResourcesFallback(ex);
    }

    public List<BookingHourlyMetricDTO> getHourlyMetricsFallback(Exception ex) {
        logger.error("Error al obtener métricas horarias de ms-report", ex);
        return List.of();
    }

    public List<ResourceUsageMetricDTO> getTopResourcesFallback(Exception ex) {
        logger.error("Error al obtener top de recursos de ms-report", ex);
        return List.of();
    }
}
