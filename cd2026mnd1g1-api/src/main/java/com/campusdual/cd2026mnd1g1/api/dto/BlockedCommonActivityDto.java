package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalTime;
import java.util.List;

/**
 * Franja recurrente de actividad común del centro.
 */
public record BlockedCommonActivityDto(
        Long id,
        List<Integer> daysOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        String reason
) {
}
