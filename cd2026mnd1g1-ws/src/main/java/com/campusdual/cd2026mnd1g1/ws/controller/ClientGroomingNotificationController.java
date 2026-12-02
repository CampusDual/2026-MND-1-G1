package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationCountDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingNotificationService;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Consulta y marca como leídos los avisos B2B de la guardería cliente autenticada.
 */
@Validated
@RestController
@RequestMapping("/api/guarderia-cliente")
@PreAuthorize("hasRole('TUTOR')")
public class ClientGroomingNotificationController {

    private final ClientGroomingNotificationService notificationService;

    public ClientGroomingNotificationController(ClientGroomingNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Lista avisos B2B propios ordenados desde el más reciente.
     *
     * @param principal identidad autenticada
     * @return avisos de la guardería vinculada
     */
    @GetMapping("/notificaciones")
    public ResponseEntity<List<ClientGroomingNotificationDto>> getMyNotifications(Principal principal) {
        return ResponseEntity.ok(this.notificationService.findMyNotifications(principal.getName()));
    }

    /**
     * Consulta el contador de avisos B2B no leídos de la guardería autenticada.
     *
     * @param principal identidad autenticada
     * @return contador calculado por el backend
     */
    @GetMapping("/notificaciones/contador")
    public ResponseEntity<ClientGroomingNotificationCountDto> getMyNotificationCount(Principal principal) {
        return ResponseEntity.ok(this.notificationService.countMyUnreadNotifications(principal.getName()));
    }

    /**
     * Consulta el detalle de un aviso propio.
     *
     * @param notificationId identificador del aviso
     * @param principal identidad autenticada
     * @return detalle del aviso
     */
    @GetMapping("/avisos/{notificationId}")
    public ResponseEntity<ClientGroomingNotificationDetailDto> getMyNotification(
            @PathVariable @Min(1) Long notificationId,
            Principal principal
    ) {
        return ResponseEntity.ok(this.notificationService.findMyNotification(
                notificationId,
                principal.getName()
        ));
    }

    /**
     * Marca de forma idempotente un aviso propio como leído.
     *
     * @param notificationId identificador del aviso
     * @param principal identidad autenticada
     * @return respuesta sin contenido
     */
    @PostMapping("/avisos/{notificationId}/lectura")
    public ResponseEntity<Void> markMyNotificationAsRead(
            @PathVariable @Min(1) Long notificationId,
            Principal principal
    ) {
        this.notificationService.markMyNotificationAsRead(notificationId, principal.getName());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
