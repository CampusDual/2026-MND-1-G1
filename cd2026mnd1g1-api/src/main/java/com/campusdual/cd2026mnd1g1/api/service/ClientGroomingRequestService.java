package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingDogDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.CreateClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestDetailDto;

import java.util.List;

/**
 * Contrato del catálogo y solicitudes de peluquería para guarderías cliente.
 */
public interface ClientGroomingRequestService {

    /** Lista las solicitudes de la guardería autenticada, de más reciente a más antigua. */
    List<ClientGroomingRequestDto> findMyRequests(String username);

    /** Consulta una solicitud únicamente si pertenece a la guardería autenticada. */
    ClientGroomingRequestDetailDto findMyRequest(Long requestId, String username);

    /** Lista los servicios activos disponibles para la cuenta cliente. */
    List<ClientGroomingServiceDto> findAvailableServices(String username);

    /** Consulta un servicio activo disponible por identificador. */
    ClientGroomingServiceDto findAvailableService(Long serviceId, String username);

    /** Lista los perros activos del centro cliente autenticado. */
    List<ClientGroomingDogDto> findAvailableDogs(String username);

    /** Crea una solicitud pendiente sin crear una cita. */
    GroomingRequestDetailDto createRequest(
            CreateClientGroomingRequestDto request,
            String username
    );
}
