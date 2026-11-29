package org.campuslab.bff.client;

import org.campuslab.bff.dto.BookingHourlyMetricDTO;
import org.campuslab.bff.dto.CycleTimeDTO;
import org.campuslab.bff.dto.ResourceUsageMetricDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Cliente Feign para comunicación con ms-report.
 *
 * Tres endpoints reales — ver ReportController de ms-campuslab-report.
 * Leen de tablas que solo se llenan consumiendo Kafka ("bookings.events" y
 * "audit.timeline"); sin Kafka corriendo o sin reservas recientes devuelven
 * listas vacías o un resumen sin datos (no es un error).
 */
@FeignClient(
        name = "ms-report",
        url = "${microservice.report.url:http://localhost:8083}",
        configuration = org.campuslab.bff.config.FeignConfig.class
)
public interface ReportClient {

    /** range solo admite "last24h" (único valor que acepta el backend real). */
    @GetMapping("/api/report/kpis")
    ResponseEntity<List<BookingHourlyMetricDTO>> getHourlyMetrics(@RequestParam String range);

    /** range solo admite "last7d" (único valor que acepta el backend real). */
    @GetMapping("/api/report/top-resources")
    ResponseEntity<List<ResourceUsageMetricDTO>> getTopResources(@RequestParam String range);

    /** range admite "last24h", "last7d" y "last30d". Tiempo de ciclo de las reservas (tópico audit.timeline). */
    @GetMapping("/api/report/cycle-time")
    ResponseEntity<CycleTimeDTO> getCycleTime(@RequestParam String range);
}
