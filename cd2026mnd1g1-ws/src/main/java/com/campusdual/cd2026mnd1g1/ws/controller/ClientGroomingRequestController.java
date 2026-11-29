package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingDogDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.CreateClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestDetailDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Catálogo y solicitudes de peluquería para una guardería cliente autenticada.
 */
@Validated
@RestController
@RequestMapping("/api/guarderia-cliente")
@PreAuthorize("hasRole('TUTOR')")
public class ClientGroomingRequestController {

    private final ClientGroomingRequestService groomingRequestService;

    public ClientGroomingRequestController(
            ClientGroomingRequestService groomingRequestService
    ) {
        this.groomingRequestService = groomingRequestService;
    }

    /** Lista los servicios activos disponibles. */
    @GetMapping("/servicios")
    public ResponseEntity<List<ClientGroomingServiceDto>> getServices(Principal principal) {
        return ResponseEntity.ok(this.groomingRequestService.findAvailableServices(principal.getName()));
    }

    /** Consulta un servicio activo disponible. */
    @GetMapping("/servicios/{id}")
    public ResponseEntity<ClientGroomingServiceDto> getService(
            @PathVariable @Min(1) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.groomingRequestService.findAvailableService(
                id,
                principal.getName()
        ));
    }

    /** Lista los perros activos de la guardería cliente. */
    @GetMapping("/perros")
    public ResponseEntity<List<ClientGroomingDogDto>> getDogs(Principal principal) {
        return ResponseEntity.ok(this.groomingRequestService.findAvailableDogs(principal.getName()));
    }

    /** Lista las solicitudes creadas por la guardería cliente autenticada. */
    @GetMapping("/solicitudes")
    public ResponseEntity<List<ClientGroomingRequestDto>> getMyRequests(Principal principal) {
        return ResponseEntity.ok(this.groomingRequestService.findMyRequests(principal.getName()));
    }

    /** Consulta una solicitud únicamente si pertenece a la guardería autenticada. */
    @GetMapping("/solicitudes/{id}")
    public ResponseEntity<ClientGroomingRequestDetailDto> getMyRequest(
            @PathVariable @Min(1) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.groomingRequestService.findMyRequest(id, principal.getName()));
    }

    /** Crea una solicitud pendiente sin crear una cita. */
    @PostMapping("/solicitudes")
    public ResponseEntity<GroomingRequestDetailDto> createRequest(
            @Valid @RequestBody CreateClientGroomingRequestDto request,
            Principal principal
    ) {
        GroomingRequestDetailDto created = this.groomingRequestService.createRequest(
                request,
                principal.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
