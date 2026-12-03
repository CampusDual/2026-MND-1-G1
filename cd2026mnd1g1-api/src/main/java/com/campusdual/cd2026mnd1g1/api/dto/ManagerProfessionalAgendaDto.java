package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Agenda de solo lectura de un profesional del centro del gerente.
 */
public record ManagerProfessionalAgendaDto(
        Long professionalId,
        String professionalName,
        String role,
        LocalDate date,
        Long groupId,
        String groupName,
        String shift,
        List<Integer> workDays,
        List<ManagerDaycareServiceDto> daycareServices,
        List<ManagerGroomingServiceDto> groomingServices,
        List<ManagerBlockedActivityDto> blockedActivities
) {
}
