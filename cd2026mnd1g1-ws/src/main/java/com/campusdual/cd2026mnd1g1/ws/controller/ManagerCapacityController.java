package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerCapacityChangeDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupCapacityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupOccupancyDto;
import com.campusdual.cd2026mnd1g1.api.dto.UpdateManagerGroupCapacityRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerCapacityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Consulta la ocupación y configura el aforo por grupo para gerencia.
 */
@Validated
@RestController
@RequestMapping("/api/gerente")
@PreAuthorize("hasRole('GERENTE')")
public class ManagerCapacityController {

    private final ManagerCapacityService managerCapacityService;

    public ManagerCapacityController(ManagerCapacityService managerCapacityService) {
        this.managerCapacityService = managerCapacityService;
    }

    /**
     * Consulta la ocupación por franjas de los grupos del centro autenticado.
     *
     * @param date fecha consultada
     * @param principal identidad autenticada
     * @return ocupación de los grupos propios
     */
    @GetMapping("/ocupacion")
    public ResponseEntity<List<ManagerGroupOccupancyDto>> getOccupancy(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Principal principal
    ) {
        return ResponseEntity.ok(this.managerCapacityService.findOccupancy(date, principal.getName()));
    }

    /**
     * Lista los límites actuales por grupo del centro autenticado.
     *
     * @param principal identidad autenticada
     * @return límites configurados
     */
    @GetMapping("/aforo")
    public ResponseEntity<List<ManagerGroupCapacityDto>> getGroupCapacities(Principal principal) {
        return ResponseEntity.ok(this.managerCapacityService.findGroupCapacities(principal.getName()));
    }

    /**
     * Lista los cambios de aforo realizados en el centro autenticado.
     *
     * @param principal identidad autenticada
     * @return historial ordenado del más reciente al más antiguo
     */
    @GetMapping("/aforo/modificaciones")
    public ResponseEntity<List<ManagerCapacityChangeDto>> getCapacityChanges(Principal principal) {
        return ResponseEntity.ok(this.managerCapacityService.findCapacityChanges(principal.getName()));
    }

    /**
     * Actualiza el límite de un grupo y registra quién y cuándo lo modificó.
     *
     * @param groupId grupo del centro autenticado
     * @param request límite positivo nuevo
     * @param principal identidad autenticada
     * @return límite vigente
     */
    @PutMapping("/aforo/{groupId}")
    public ResponseEntity<ManagerGroupCapacityDto> updateGroupCapacity(
            @PathVariable @PositiveOrZero Long groupId,
            @Valid @RequestBody UpdateManagerGroupCapacityRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.ok(
                this.managerCapacityService.updateGroupCapacity(groupId, request, principal.getName())
        );
    }
}
