package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.AssignGroupCaregiverRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.BlockedCommonActivityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerCaregiverOptionDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareGroupDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveBlockedCommonActivityRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveManagerDaycareGroupRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerGroupManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.security.Principal;
import java.util.List;

/**
 * Endpoints de organización de grupos, cuidadores y actividades comunes para gerencia.
 */
@Validated
@RestController
@RequestMapping("/api/gerente")
@PreAuthorize("hasRole('GERENTE')")
public class ManagerGroupManagementController {

    private final ManagerGroupManagementService managementService;

    public ManagerGroupManagementController(ManagerGroupManagementService managementService) {
        this.managementService = managementService;
    }

    /**
     * Lista grupos y patrón semanal del centro autenticado.
     *
     * @param principal identidad autenticada
     * @return grupos propios
     */
    @GetMapping("/grupos")
    public ResponseEntity<List<ManagerDaycareGroupDto>> getGroups(Principal principal) {
        return ResponseEntity.ok(this.managementService.findGroups(principal.getName()));
    }

    /**
     * Lista cuidadores activos del centro autenticado.
     *
     * @param principal identidad autenticada
     * @return cuidadores propios
     */
    @GetMapping("/cuidadores")
    public ResponseEntity<List<ManagerCaregiverOptionDto>> getCaregivers(Principal principal) {
        return ResponseEntity.ok(this.managementService.findCaregivers(principal.getName()));
    }

    /**
     * Crea un grupo con aforo y patrón semanal.
     *
     * @param request datos permitidos del grupo
     * @param principal identidad autenticada
     * @return grupo creado
     */
    @PostMapping("/grupos")
    public ResponseEntity<ManagerDaycareGroupDto> createGroup(
            @Valid @RequestBody SaveManagerDaycareGroupRequestDto request,
            Principal principal
    ) {
        ManagerDaycareGroupDto created = this.managementService.createGroup(request, principal.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.groupId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Actualiza un grupo del centro autenticado.
     *
     * @param groupId identificador de grupo
     * @param request campos permitidos
     * @param principal identidad autenticada
     * @return grupo actualizado
     */
    @PutMapping("/grupos/{groupId}")
    public ResponseEntity<ManagerDaycareGroupDto> updateGroup(
            @PathVariable @Min(0) Long groupId,
            @Valid @RequestBody SaveManagerDaycareGroupRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.ok(
                this.managementService.updateGroup(groupId, request, principal.getName())
        );
    }

    /**
     * Da de baja lógicamente un grupo y conserva sus referencias históricas.
     *
     * @param groupId identificador de grupo
     * @param principal identidad autenticada
     * @return respuesta sin contenido
     */
    @DeleteMapping("/grupos/{groupId}")
    public ResponseEntity<Void> deactivateGroup(
            @PathVariable @Min(0) Long groupId,
            Principal principal
    ) {
        this.managementService.deactivateGroup(groupId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Asigna o desasigna un cuidador, liberando la asignación anterior.
     *
     * @param groupId identificador de grupo
     * @param request cuidador permitido
     * @param principal identidad autenticada
     * @return grupo resultante
     */
    @PutMapping("/grupos/{groupId}/cuidador")
    public ResponseEntity<ManagerDaycareGroupDto> assignCaregiver(
            @PathVariable @Min(0) Long groupId,
            @Valid @RequestBody AssignGroupCaregiverRequestDto request,
            Principal principal
    ) {
        Long caregiverId = request == null ? null : request.caregiverId();
        return ResponseEntity.ok(
                this.managementService.assignCaregiver(groupId, caregiverId, principal.getName())
        );
    }

    /**
     * Lista las franjas bloqueadas activas del centro autenticado.
     *
     * @param principal identidad autenticada
     * @return franjas activas
     */
    @GetMapping("/franjas-bloqueadas")
    public ResponseEntity<List<BlockedCommonActivityDto>> getBlockedActivities(Principal principal) {
        return ResponseEntity.ok(this.managementService.findBlockedActivities(principal.getName()));
    }

    /**
     * Crea una franja bloqueada y recurrente.
     *
     * @param request días, horas y motivo
     * @param principal identidad autenticada
     * @return franja creada
     */
    @PostMapping("/franjas-bloqueadas")
    public ResponseEntity<BlockedCommonActivityDto> createBlockedActivity(
            @Valid @RequestBody SaveBlockedCommonActivityRequestDto request,
            Principal principal
    ) {
        BlockedCommonActivityDto created =
                this.managementService.createBlockedActivity(request, principal.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Modifica una franja bloqueada propia.
     *
     * @param slotId identificador de franja
     * @param request nuevos días, horas y motivo
     * @param principal identidad autenticada
     * @return franja actualizada
     */
    @PutMapping("/franjas-bloqueadas/{slotId}")
    public ResponseEntity<BlockedCommonActivityDto> updateBlockedActivity(
            @PathVariable @Min(0) Long slotId,
            @Valid @RequestBody SaveBlockedCommonActivityRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.ok(
                this.managementService.updateBlockedActivity(slotId, request, principal.getName())
        );
    }

    /**
     * Desactiva una franja propia y conserva el historial de auditoría.
     *
     * @param slotId identificador de franja
     * @param principal identidad autenticada
     * @return respuesta sin contenido
     */
    @DeleteMapping("/franjas-bloqueadas/{slotId}")
    public ResponseEntity<Void> deactivateBlockedActivity(
            @PathVariable @Min(0) Long slotId,
            Principal principal
    ) {
        this.managementService.deactivateBlockedActivity(slotId, principal.getName());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
