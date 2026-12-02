package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;

/**
 * Ocupación prevista por franja para un grupo y una fecha.
 */
public record ManagerGroupOccupancyDto(
        LocalDate date,
        Long groupId,
        String groupName,
        int capacityPerSlot,
        long morningOccupied,
        long morningRemaining,
        double morningOccupancyPercent,
        long afternoonOccupied,
        long afternoonRemaining,
        double afternoonOccupancyPercent
) {
}
