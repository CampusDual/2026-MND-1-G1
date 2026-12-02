package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerCapacityChangeDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupCapacityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupOccupancyDto;
import com.campusdual.cd2026mnd1g1.api.dto.UpdateManagerGroupCapacityRequestDto;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de consulta de ocupación y configuración del aforo por grupo.
 */
public interface ManagerCapacityService {

    /** Consulta la ocupación por franja de los grupos del centro autenticado. */
    List<ManagerGroupOccupancyDto> findOccupancy(LocalDate date, String username);

    /** Lista los límites actuales de los grupos del centro autenticado. */
    List<ManagerGroupCapacityDto> findGroupCapacities(String username);

    /** Consulta el historial de cambios de aforo del centro autenticado. */
    List<ManagerCapacityChangeDto> findCapacityChanges(String username);

    /** Actualiza el límite de un grupo y registra la auditoría en la misma transacción. */
    ManagerGroupCapacityDto updateGroupCapacity(
            Long groupId,
            UpdateManagerGroupCapacityRequestDto request,
            String username
    );
}
