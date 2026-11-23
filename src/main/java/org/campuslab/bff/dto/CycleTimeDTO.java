package org.campuslab.bff.dto;

/**
 * Refleja CycleTimeResponse de ms-campuslab-report (GET /api/report/cycle-time, vía el BFF): tiempo de ciclo de las
 * reservas (solicitud -> devolución), calculado con los resúmenes que audit publica en el tópico Kafka "audit.timeline".
 *
 * avgCycleMinutes y maxCycleMinutes vienen null mientras no haya reservas devueltas en la ventana. Cuando ms-report no
 * responde, el BFF devuelve este mismo objeto en cero (no es un error: simplemente aún no hay datos).
 */
public record CycleTimeDTO(
        int days,
        long returned,
        long cancelled,
        long inProgress,
        Double avgCycleMinutes,
        Double maxCycleMinutes) {

    /** Sin datos: lo que ve el frontend cuando ms-report no respondió. */
    public static CycleTimeDTO empty(int days) {
        return new CycleTimeDTO(days, 0, 0, 0, null, null);
    }
}
