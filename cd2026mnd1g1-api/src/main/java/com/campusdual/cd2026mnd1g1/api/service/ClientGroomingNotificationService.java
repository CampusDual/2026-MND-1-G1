package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationCountDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDto;

import java.util.List;

/**
 * Operaciones de consulta de avisos de peluquería B2B de la guardería autenticada.
 */
public interface ClientGroomingNotificationService {

    /**
     * Lista avisos de la guardería cliente autenticada por fecha descendente.
     *
     * @param username identidad autenticada
     * @return avisos propios
     */
    List<ClientGroomingNotificationDto> findMyNotifications(String username);

    /**
     * Calcula avisos no leídos para la guardería cliente autenticada.
     *
     * @param username identidad autenticada
     * @return contador de avisos no leídos
     */
    ClientGroomingNotificationCountDto countMyUnreadNotifications(String username);

    /**
     * Consulta un aviso únicamente si pertenece a la guardería autenticada.
     *
     * @param notificationId identificador del aviso
     * @param username identidad autenticada
     * @return detalle autorizado
     */
    ClientGroomingNotificationDetailDto findMyNotification(Long notificationId, String username);

    /**
     * Marca como leído un aviso propio; la operación es idempotente.
     *
     * @param notificationId identificador del aviso
     * @param username identidad autenticada
     */
    void markMyNotificationAsRead(Long notificationId, String username);
}
