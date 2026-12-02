package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Límite actual de aforo de un grupo del centro del gerente.
 */
public record ManagerGroupCapacityDto(
        Long groupId,
        String groupName,
        int capacityMax
) {
}
