package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Resumen de incidencias del día para el centro del gerente autenticado.
 */
public record ManagerIncidentSummaryDto(
        long total,
        long leves,
        long moderadas,
        long graves
) {
}
