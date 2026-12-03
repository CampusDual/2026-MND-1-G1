package com.campusdual.cd2026mnd1g1.api.dto;

import java.util.List;

/**
 * Grupo, patrón semanal, aforo y cuidador asignado.
 */
public record ManagerDaycareGroupDto(
        Long groupId,
        String name,
        String room,
        String shift,
        List<Integer> daysOfWeek,
        int capacityMax,
        Long caregiverId,
        String caregiverName,
        boolean active
) {
}
