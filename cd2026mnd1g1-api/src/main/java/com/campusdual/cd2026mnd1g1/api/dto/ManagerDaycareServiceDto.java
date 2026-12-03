package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos operativos mínimos de una estancia de guardería.
 */
public record ManagerDaycareServiceDto(
        Long reservationId,
        Long dogId,
        String dogName,
        LocalDate date,
        String modality,
        String status,
        Long groupId,
        String groupName,
        Long caregiverId,
        String caregiverName,
        String shift,
        List<Integer> workDays,
        LocalDateTime arrivalAt,
        LocalDateTime departureAt,
        List<ManagerCareEventDto> careEvents
) {
}
