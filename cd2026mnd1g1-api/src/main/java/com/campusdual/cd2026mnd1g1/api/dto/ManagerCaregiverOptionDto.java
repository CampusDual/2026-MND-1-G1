package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Cuidador activo del centro y su asignación vigente, si existe.
 */
public record ManagerCaregiverOptionDto(
        Long caregiverId,
        String name,
        Long groupId,
        String groupName
) {
}
