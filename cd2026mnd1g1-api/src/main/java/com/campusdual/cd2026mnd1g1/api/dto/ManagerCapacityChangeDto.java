package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;

/**
 * Cambio auditado del límite de aforo de un grupo.
 */
public record ManagerCapacityChangeDto(
        Long id,
        Long groupId,
        String groupName,
        int previousCapacity,
        int newCapacity,
        String changedBy,
        LocalDateTime changedAt
) {
}
