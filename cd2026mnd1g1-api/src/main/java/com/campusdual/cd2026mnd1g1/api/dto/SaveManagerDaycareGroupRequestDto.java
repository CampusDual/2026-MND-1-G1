package com.campusdual.cd2026mnd1g1.api.dto;

import java.util.List;

/**
 * Campos permitidos para crear o actualizar un grupo.
 */
public record SaveManagerDaycareGroupRequestDto(
        String name,
        String room,
        String shift,
        List<Integer> daysOfWeek,
        Integer capacityMax
) {
}
