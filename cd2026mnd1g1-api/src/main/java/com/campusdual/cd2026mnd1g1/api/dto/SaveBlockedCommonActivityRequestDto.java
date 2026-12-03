package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalTime;
import java.util.List;

/**
 * Campos permitidos para registrar o modificar una franja bloqueada.
 */
public record SaveBlockedCommonActivityRequestDto(
        List<Integer> daysOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        String reason
) {
}
