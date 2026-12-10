package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingDogDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingAppointmentDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingServicePriceDto;
import com.campusdual.cd2026mnd1g1.api.dto.CreateClientGroomingRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentLocationDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentStatusDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestOriginDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestStatusDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingRequestService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.DogEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingRequestEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingRequestStatus;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ReservationDateNotAllowedException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.DogRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingRequestRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Implementa el catálogo y la creación de solicitudes B2B.
 */
@Service
@Transactional(readOnly = true)
public class ClientGroomingRequestServiceImpl implements ClientGroomingRequestService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Europe/Madrid");

    private final ClientDaycareAccountResolver clientAccountResolver;
    private final GroomingServiceRepository serviceRepository;
    private final DogRepository dogRepository;
    private final GroomingRequestRepository requestRepository;
    private final GroomingAppointmentRepository appointmentRepository;
    private final Clock receptionClock;

    public ClientGroomingRequestServiceImpl(
            ClientDaycareAccountResolver clientAccountResolver,
            GroomingServiceRepository serviceRepository,
            DogRepository dogRepository,
            GroomingRequestRepository requestRepository,
            GroomingAppointmentRepository appointmentRepository,
            Clock receptionClock
    ) {
        this.clientAccountResolver = clientAccountResolver;
        this.serviceRepository = serviceRepository;
        this.dogRepository = dogRepository;
        this.requestRepository = requestRepository;
        this.appointmentRepository = appointmentRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    public List<ClientGroomingRequestDto> findMyRequests(String username) {
        UserEntity client = findAuthenticatedClient(username);
        List<GroomingRequestEntity> requests = this.requestRepository.findClientRequests(
                client.getCenter().getId(),
                CenterType.CLIENTE
        );
        Map<Long, List<ClientGroomingAppointmentDto>> appointments = findLinkedAppointments(requests);
        return requests.stream()
                .map(request -> toClientRequestDto(
                        request,
                        appointments.getOrDefault(request.getId(), List.of())
                ))
                .toList();
    }

    @Override
    public ClientGroomingRequestDetailDto findMyRequest(Long requestId, String username) {
        validateId(requestId, "El identificador de solicitud no es válido");
        UserEntity client = findAuthenticatedClient(username);
        GroomingRequestEntity request = this.requestRepository.findClientRequest(
                        requestId,
                        client.getCenter().getId(),
                        CenterType.CLIENTE
                )
                .orElseThrow(() -> new ResourceNotFoundException("No existe la solicitud indicada"));
        List<ClientGroomingAppointmentDto> appointments = findLinkedAppointments(List.of(request))
                .getOrDefault(request.getId(), List.of());
        return new ClientGroomingRequestDetailDto(
                request.getId(),
                request.getCreatedAt(),
                request.getDog().getId(),
                request.getDog().getName(),
                serviceNames(request),
                servicePrices(request),
                request.getRequestedDate(),
                request.getRequestedTime(),
                request.getNotes(),
                GroomingRequestStatusDto.valueOf(request.getStatus().name()),
                firstAppointmentLocation(appointments),
                appointments
        );
    }

    @Override
    public List<ClientGroomingServiceDto> findAvailableServices(String username) {
        findAuthenticatedClient(username);
        return this.serviceRepository.findAvailableCustomerServices().stream()
                .map(service -> new ClientGroomingServiceDto(
                        service.getId(),
                        service.getName(),
                        service.getDurationMinutes(),
                        service.getPrice()
                ))
                .toList();
    }

    @Override
    public ClientGroomingServiceDto findAvailableService(Long serviceId, String username) {
        validateId(serviceId, "El identificador del servicio no es válido");
        findAuthenticatedClient(username);
        GroomingServiceEntity service = this.serviceRepository.findAvailableCustomerService(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el servicio disponible indicado"));
        return new ClientGroomingServiceDto(
                service.getId(),
                service.getName(),
                service.getDurationMinutes(),
                service.getPrice()
        );
    }

    @Override
    public List<ClientGroomingDogDto> findAvailableDogs(String username) {
        UserEntity client = findAuthenticatedClient(username);
        return this.dogRepository.findActiveClientGroomingDogs(client.getCenter().getId()).stream()
                .map(dog -> new ClientGroomingDogDto(dog.getId(), dog.getName()))
                .toList();
    }

    @Override
    @Transactional
    public GroomingRequestDetailDto createRequest(
            CreateClientGroomingRequestDto request,
            String username
    ) {
        validateRequest(request);
        UserEntity client = findAuthenticatedClient(username);
        Long centerId = client.getCenter().getId();
        GroomingServiceEntity service = this.serviceRepository.findAvailableCustomerService(request.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio disponible indicado"
                ));
        DogEntity dog = this.dogRepository.findActiveClientGroomingDog(request.dogId(), centerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el perro activo de la guardería indicado"
                ));
        validateProposedDate(request.date(), request.time());

        GroomingRequestEntity entity = new GroomingRequestEntity();
        entity.setCustomerCenter(client.getCenter());
        entity.setDog(dog);
        entity.setRequestedDate(request.date());
        entity.setRequestedTime(request.time());
        entity.setStatus(GroomingRequestStatus.SOLICITADA);
        entity.setNotes(normalizeNotes(request.notes()));
        entity.setLocation("EN_INSTALACIONES");
        entity.setCreatedAt(LocalDateTime.now(this.receptionClock));
        entity.setServices(new LinkedHashSet<>(List.of(service)));
        GroomingRequestEntity saved = this.requestRepository.saveAndFlush(entity);

        return new GroomingRequestDetailDto(
                saved.getId(),
                dog.getId(),
                dog.getName(),
                client.getCenter().getName(),
                List.of(service.getName()),
                saved.getRequestedDate(),
                saved.getRequestedTime(),
                GroomingRequestStatusDto.SOLICITADA,
                GroomingRequestOriginDto.B2B,
                saved.getNotes()
        );
    }

    private UserEntity findAuthenticatedClient(String username) {
        return this.clientAccountResolver.findAuthenticatedClient(username);
    }

    private void validateRequest(CreateClientGroomingRequestDto request) {
        if (request == null
                || request.serviceId() == null
                || request.serviceId() < 1
                || request.dogId() == null
                || request.dogId() < 1
                || request.date() == null) {
            throw new IllegalArgumentException("Servicio, perro y fecha son obligatorios");
        }
        if (request.notes() != null && request.notes().length() > 2000) {
            throw new IllegalArgumentException("Las observaciones no pueden superar 2000 caracteres");
        }
    }

    private void validateProposedDate(LocalDate date, LocalTime time) {
        LocalDate today = LocalDate.now(this.receptionClock.withZone(BUSINESS_ZONE));
        if (date.isBefore(today)) {
            throw new ReservationDateNotAllowedException(
                    "La fecha propuesta no puede ser anterior al día actual"
            );
        }
        if (date.equals(today) && time != null) {
            LocalDateTime proposed = LocalDateTime.of(date, time);
            if (proposed.isBefore(LocalDateTime.now(this.receptionClock.withZone(BUSINESS_ZONE)))) {
                throw new ReservationDateNotAllowedException(
                        "La hora propuesta no puede ser anterior al momento actual"
                );
            }
        }
    }

    private void validateId(Long id, String message) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException(message);
        }
    }

    private String normalizeNotes(String notes) {
        if (notes == null) {
            return null;
        }
        String normalized = notes.strip();
        return normalized.isEmpty() ? null : normalized;
    }

    private Map<Long, List<ClientGroomingAppointmentDto>> findLinkedAppointments(
            List<GroomingRequestEntity> requests
    ) {
        if (requests.isEmpty()) {
            return Map.of();
        }
        List<Long> requestIds = requests.stream().map(GroomingRequestEntity::getId).toList();
        Map<Long, Long> dogIdsByRequest = new HashMap<>();
        for (GroomingRequestEntity request : requests) {
            dogIdsByRequest.put(request.getId(), request.getDog().getId());
        }

        Map<Long, List<ClientGroomingAppointmentDto>> appointmentsByRequest = new HashMap<>();
        for (GroomingAppointmentEntity appointment :
                this.appointmentRepository.findLinkedClientAppointments(requestIds)) {
            if (appointment.getRequest() == null
                    || appointment.getDog() == null
                    || !Objects.equals(
                            dogIdsByRequest.get(appointment.getRequest().getId()),
                            appointment.getDog().getId()
                    )) {
                continue;
            }
            appointmentsByRequest.computeIfAbsent(
                            appointment.getRequest().getId(),
                            ignored -> new ArrayList<>()
                    )
                    .add(new ClientGroomingAppointmentDto(
                            appointment.getStartAt().toLocalDate(),
                            appointment.getStartAt().toLocalTime(),
                            GroomingAppointmentStatusDto.valueOf(appointment.getStatus().name()),
                            appointment.getLocation() == null
                                    ? null
                                    : GroomingAppointmentLocationDto.valueOf(appointment.getLocation())
                    ));
        }
        return appointmentsByRequest;
    }

    private GroomingAppointmentLocationDto firstAppointmentLocation(
            List<ClientGroomingAppointmentDto> appointments
    ) {
        return appointments.stream()
                .map(ClientGroomingAppointmentDto::location)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private ClientGroomingRequestDto toClientRequestDto(
            GroomingRequestEntity request,
            List<ClientGroomingAppointmentDto> appointments
    ) {
        return new ClientGroomingRequestDto(
                request.getId(),
                request.getCreatedAt(),
                request.getDog().getId(),
                request.getDog().getName(),
                serviceNames(request),
                servicePrices(request),
                GroomingRequestStatusDto.valueOf(request.getStatus().name()),
                !appointments.isEmpty(),
                firstAppointmentLocation(appointments)
        );
    }

    private List<String> serviceNames(GroomingRequestEntity request) {
        return request.getServices().stream()
                .map(GroomingServiceEntity::getName)
                .sorted()
                .toList();
    }

    private List<ClientGroomingServicePriceDto> servicePrices(GroomingRequestEntity request) {
        return request.getServices().stream()
                .sorted((first, second) -> first.getName().compareTo(second.getName()))
                .map(service -> new ClientGroomingServicePriceDto(service.getName(), service.getPrice()))
                .toList();
    }
}
