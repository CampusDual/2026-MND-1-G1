package com.campusdual.cd2026mnd1g1.api.dto;

import java.util.List;

/**
 * Profesional disponible para consulta de gerencia.
 */
public record ManagerProfessionalOptionDto(
        Long id,
        String name,
        String role,
        Long groupId,
        String groupName,
        String shift,
        List<Integer> workDays
) {
}
