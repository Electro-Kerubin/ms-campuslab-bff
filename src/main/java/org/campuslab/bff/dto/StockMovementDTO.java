package org.campuslab.bff.dto;

/** Un movimiento del historial de stock (GET /api/catalog/resources/{id}/movements). */
public record StockMovementDTO(
        Long id,
        String movementType,
        Integer quantity,
        Long referenceBookingId,
        String occurredAt,
        String note,
        String performedBy
) {}
