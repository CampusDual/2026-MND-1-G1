package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingTrackedServiceDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingServiceTrackingService;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Consulta solo lectura de servicios B2B confirmados y finalizados.
 */
@Validated
@RestController
@RequestMapping("/api/guarderia-cliente/servicios-seguimiento")
@PreAuthorize("hasRole('TUTOR')")
public class ClientGroomingServiceTrackingController {

    private final ClientGroomingServiceTrackingService trackingService;

    public ClientGroomingServiceTrackingController(
            ClientGroomingServiceTrackingService trackingService
    ) {
        this.trackingService = trackingService;
    }

    /**
     * Lista servicios futuros confirmados y el histórico de servicios finalizados.
     *
     * @param principal identidad autenticada
     * @return servicios propios de la guardería cliente
     */
    @GetMapping
    public ResponseEntity<List<ClientGroomingTrackedServiceDto>> getMyServices(Principal principal) {
        return ResponseEntity.ok(this.trackingService.findMyServices(principal.getName()));
    }

    /**
     * Consulta un servicio propio únicamente si está confirmado o finalizado.
     *
     * @param id identificador de la cita
     * @param principal identidad autenticada
     * @return detalle del servicio permitido
     */
    @GetMapping("/{id}")
    public ResponseEntity<ClientGroomingTrackedServiceDto> getMyService(
            @PathVariable @Min(0) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.trackingService.findMyService(id, principal.getName()));
    }
}
