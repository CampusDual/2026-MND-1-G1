package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.BlockedCommonActivityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerCaregiverOptionDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareGroupDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveBlockedCommonActivityRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveManagerDaycareGroupRequestDto;

import java.util.List;

/**
 * Contrato de organización de grupos, cuidadores y franjas del centro del gerente autenticado.
 */
public interface ManagerGroupManagementService {

    /** Lista los grupos del centro autenticado. */
    List<ManagerDaycareGroupDto> findGroups(String username);

    /** Lista cuidadores activos del centro autenticado. */
    List<ManagerCaregiverOptionDto> findCaregivers(String username);

    /** Crea un grupo y registra su configuración inicial. */
    ManagerDaycareGroupDto createGroup(SaveManagerDaycareGroupRequestDto request, String username);

    /** Actualiza la configuración de un grupo del centro autenticado. */
    ManagerDaycareGroupDto updateGroup(
            Long groupId,
            SaveManagerDaycareGroupRequestDto request,
            String username
    );

    /** Da de baja lógicamente un grupo sin eliminar su historial. */
    void deactivateGroup(Long groupId, String username);

    /** Asigna o desasigna un cuidador, liberando su asignación anterior si procede. */
    ManagerDaycareGroupDto assignCaregiver(Long groupId, Long caregiverId, String username);

    /** Lista las franjas activas del centro autenticado. */
    List<BlockedCommonActivityDto> findBlockedActivities(String username);

    /** Registra una franja bloqueada recurrente. */
    BlockedCommonActivityDto createBlockedActivity(
            SaveBlockedCommonActivityRequestDto request,
            String username
    );

    /** Modifica una franja bloqueada del centro autenticado. */
    BlockedCommonActivityDto updateBlockedActivity(
            Long slotId,
            SaveBlockedCommonActivityRequestDto request,
            String username
    );

    /** Desactiva una franja bloqueada y conserva su auditoría. */
    void deactivateBlockedActivity(Long slotId, String username);
}
