package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingTrackedServiceDto;

import java.util.List;

/**
 * Contrato de consulta de servicios B2B confirmados y finalizados.
 */
public interface ClientGroomingServiceTrackingService {

    /** Lista servicios de la guardería cliente autenticada. */
    List<ClientGroomingTrackedServiceDto> findMyServices(String username);

    /** Consulta un servicio confirmado o finalizado de la guardería autenticada. */
    ClientGroomingTrackedServiceDto findMyService(Long appointmentId, String username);
}
