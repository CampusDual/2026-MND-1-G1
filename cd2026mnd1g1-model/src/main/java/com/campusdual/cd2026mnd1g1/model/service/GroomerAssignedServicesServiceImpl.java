package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerDogGroomingProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerPreviousServiceObservationDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentLocationDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentStatusDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestOriginDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.GroomerAssignedServicesService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentStatus;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceRecordEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.GroomingAppointmentNotFinalizableException;
import com.campusdual.cd2026mnd1g1.model.exception.GroomerAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentServiceNameProjection;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingDogProfileRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingServiceRecordRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Consulta y registra la finalización de servicios propios del peluquero autenticado.
 */
@Service
@Transactional(readOnly = true)
public class GroomerAssignedServicesServiceImpl implements GroomerAssignedServicesService {

    private final UserRepository userRepository;
    private final GroomingAppointmentRepository appointmentRepository;
    private final GroomingDogProfileRepository dogProfileRepository;
    private final GroomingServiceRecordRepository serviceRecordRepository;
    private final Clock receptionClock;

    public GroomerAssignedServicesServiceImpl(
            UserRepository userRepository,
            GroomingAppointmentRepository appointmentRepository,
            GroomingDogProfileRepository dogProfileRepository,
            GroomingServiceRecordRepository serviceRecordRepository,
            Clock receptionClock
    ) {
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.dogProfileRepository = dogProfileRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    public List<GroomerAssignedServiceDto> findAssignedServices(LocalDate date, String username) {
        UserEntity groomer = findAuthenticatedGroomer(username);
        LocalDate requestedDate = date == null ? LocalDate.now(this.receptionClock) : date;
        List<GroomingAppointmentEntity> appointments =
                this.appointmentRepository.findVisibleServicesAssignedToGroomer(
                        groomer.getId(),
                        groomer.getCenter().getId(),
                        requestedDate.atStartOfDay(),
                        requestedDate.plusDays(1).atStartOfDay(),
                        List.of(GroomingAppointmentStatus.CONFIRMADA, GroomingAppointmentStatus.COMPLETADA),
                        CenterType.PROPIA,
                        CenterType.CLIENTE
                );
        Map<Long, List<String>> serviceNames = findServiceNames(appointments, groomer.getCenter().getId());
        return appointments.stream()
                .map(appointment -> toDto(
                        appointment,
                        serviceNames.getOrDefault(appointment.getId(), List.of())
                ))
                .toList();
    }

    @Override
    public GroomerAssignedServiceDetailDto findAssignedService(Long appointmentId, String username) {
        if (appointmentId == null || appointmentId < 0) {
            throw new IllegalArgumentException("El identificador del servicio no es válido");
        }
        UserEntity groomer = findAuthenticatedGroomer(username);
        GroomingAppointmentEntity appointment = findGroomerAppointment(appointmentId, groomer);
        List<String> serviceNames = findServiceNames(
                List.of(appointment),
                groomer.getCenter().getId()
        ).getOrDefault(appointment.getId(), List.of());
        GroomingServiceRecordEntity completion = this.serviceRecordRepository
                .findByAppointment_Id(appointment.getId())
                .orElse(null);
        return toDetailDto(
                appointment,
                serviceNames,
                completion,
                findPreviousObservations(appointment, groomer.getCenter().getId())
        );
    }

    @Override
    public GroomerDogGroomingProfileDto findAssignedDogProfile(Long appointmentId, String username) {
        if (appointmentId == null || appointmentId < 0) {
            throw new IllegalArgumentException("El identificador del servicio no es válido");
        }
        UserEntity groomer = findAuthenticatedGroomer(username);
        GroomingAppointmentEntity appointment = findGroomerAppointment(appointmentId, groomer);
        if (appointment.getStatus() != GroomingAppointmentStatus.CONFIRMADA
                && appointment.getStatus() != GroomingAppointmentStatus.COMPLETADA) {
            throw new ResourceNotFoundException("No existe el servicio asignado indicado");
        }
        return this.dogProfileRepository.findByDog_Id(appointment.getDog().getId())
                .map(profile -> new GroomerDogGroomingProfileDto(
                        appointment.getDog().getName(),
                        profile.getCoatType(),
                        profile.getNotes(),
                        appointment.getDog().getTemperament()
                ))
                .orElseGet(() -> new GroomerDogGroomingProfileDto(
                        appointment.getDog().getName(),
                        null,
                        null,
                        appointment.getDog().getTemperament()
                ));
    }

    @Override
    @Transactional
    public GroomingServiceCompletionDto completeAssignedService(
            Long appointmentId,
            GroomingServiceCompletionRequestDto request,
            String username
    ) {
        if (appointmentId == null || appointmentId < 0) {
            throw new IllegalArgumentException("El identificador del servicio no es válido");
        }
        if (request == null) {
            throw new IllegalArgumentException("Los datos del servicio realizado son obligatorios");
        }
        UserEntity groomer = findAuthenticatedGroomer(username);
        GroomingAppointmentEntity appointment = this.appointmentRepository
                .findGroomerServiceForUpdate(
                        appointmentId,
                        groomer.getId(),
                        groomer.getCenter().getId(),
                        CenterType.PROPIA,
                        CenterType.CLIENTE
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio asignado indicado"
                ));
        if (appointment.getStatus() != GroomingAppointmentStatus.CONFIRMADA) {
            throw new GroomingAppointmentNotFinalizableException(appointment.getStatus());
        }
        String observations = normalizeObservations(request.observations());
        GroomingServiceRecordEntity record = new GroomingServiceRecordEntity();
        record.setAppointment(appointment);
        record.setGroomer(groomer);
        record.setCompletedAt(LocalDateTime.now(this.receptionClock));
        record.setObservations(observations);
        this.serviceRecordRepository.save(record);
        appointment.setStatus(GroomingAppointmentStatus.COMPLETADA);

        List<String> serviceNames = findServiceNames(
                List.of(appointment),
                groomer.getCenter().getId()
        ).getOrDefault(appointment.getId(), List.of());
        return new GroomingServiceCompletionDto(
                appointment.getId(),
                appointment.getDog().getName(),
                serviceNames,
                record.getCompletedAt(),
                observations,
                GroomingAppointmentStatusDto.COMPLETADA
        );
    }

    private GroomingAppointmentEntity findGroomerAppointment(Long appointmentId, UserEntity groomer) {
        return this.appointmentRepository.findGroomerService(
                        appointmentId,
                        groomer.getId(),
                        groomer.getCenter().getId(),
                        CenterType.PROPIA,
                        CenterType.CLIENTE
        )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio asignado indicado"
                ));
    }

    private UserEntity findAuthenticatedGroomer(String username) {
        if (username == null || username.isBlank()) {
            throw new GroomerAccountNotConfiguredException(
                    "La cuenta de peluquero no tiene un vínculo operativo válido"
            );
        }
        UserEntity groomer = this.userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new GroomerAccountNotConfiguredException(
                        "La cuenta de peluquero no tiene un vínculo operativo válido"
                ));
        if (!Boolean.TRUE.equals(groomer.getActive())
                || groomer.getCenter() == null
                || groomer.getRole() == null
                || !"PELUQUERO".equals(groomer.getRole().getName())
                || groomer.getCenter().getType() != CenterType.PROPIA
                || !Boolean.TRUE.equals(groomer.getCenter().getActive())) {
            throw new GroomerAccountNotConfiguredException(
                    "La cuenta de peluquero no está vinculada a un centro interno activo"
            );
        }
        return groomer;
    }

    private Map<Long, List<String>> findServiceNames(
            List<GroomingAppointmentEntity> appointments,
            Long centerId
    ) {
        if (appointments.isEmpty()) {
            return Map.of();
        }
        List<Long> appointmentIds = appointments.stream()
                .map(GroomingAppointmentEntity::getId)
                .toList();
        Map<Long, List<String>> namesByAppointment = new LinkedHashMap<>();
        for (GroomingAppointmentServiceNameProjection service
                : this.appointmentRepository.findServiceNames(appointmentIds, centerId)) {
            namesByAppointment.computeIfAbsent(service.getAppointmentId(), ignored -> new ArrayList<>())
                    .add(service.getServiceName());
        }
        return namesByAppointment;
    }

    private GroomerAssignedServiceDto toDto(
            GroomingAppointmentEntity appointment,
            List<String> serviceNames
    ) {
        return new GroomerAssignedServiceDto(
                appointment.getId(),
                appointment.getDog().getId(),
                appointment.getDog().getName(),
                tutorName(appointment),
                customerCenterName(appointment),
                serviceNames,
                appointment.getStartAt().toLocalDate(),
                appointment.getStartAt().toLocalTime(),
                appointment.getDurationMinutes(),
                toLocation(appointment),
                GroomingAppointmentStatusDto.valueOf(appointment.getStatus().name()),
                toOrigin(appointment)
        );
    }

    private GroomerAssignedServiceDetailDto toDetailDto(
            GroomingAppointmentEntity appointment,
            List<String> serviceNames,
            GroomingServiceRecordEntity completion,
            List<GroomerPreviousServiceObservationDto> previousObservations
    ) {
        return new GroomerAssignedServiceDetailDto(
                appointment.getId(),
                appointment.getDog().getId(),
                appointment.getDog().getName(),
                tutorName(appointment),
                customerCenterName(appointment),
                serviceNames,
                appointment.getStartAt().toLocalDate(),
                appointment.getStartAt().toLocalTime(),
                appointment.getDurationMinutes(),
                toLocation(appointment),
                GroomingAppointmentStatusDto.valueOf(appointment.getStatus().name()),
                toOrigin(appointment),
                visibleNotes(appointment),
                completion == null ? null : completion.getObservations(),
                completion == null ? null : completion.getCompletedAt(),
                previousObservations
        );
    }

    private List<GroomerPreviousServiceObservationDto> findPreviousObservations(
            GroomingAppointmentEntity appointment,
            Long centerId
    ) {
        List<GroomingServiceRecordEntity> records = this.serviceRecordRepository.findPreviousObservations(
                appointment.getDog().getId(),
                appointment.getId(),
                appointment.getStartAt(),
                centerId
        );
        List<GroomingAppointmentEntity> previousAppointments = records.stream()
                .map(GroomingServiceRecordEntity::getAppointment)
                .toList();
        Map<Long, List<String>> serviceNames = findServiceNames(previousAppointments, centerId);
        return records.stream()
                .map(record -> new GroomerPreviousServiceObservationDto(
                        record.getAppointment().getId(),
                        serviceNames.getOrDefault(record.getAppointment().getId(), List.of()),
                        record.getAppointment().getStartAt().toLocalDate(),
                        record.getObservations()
                ))
                .toList();
    }

    private String normalizeObservations(String observations) {
        if (observations == null) {
            return null;
        }
        String normalized = observations.strip();
        return normalized.isEmpty() ? null : normalized;
    }

    private String tutorName(GroomingAppointmentEntity appointment) {
        if (appointment.getDog().getCenter().getType() != CenterType.PROPIA
                || appointment.getDog().getTutor() == null) {
            return null;
        }
        return appointment.getDog().getTutor().getFirstName() + " "
                + appointment.getDog().getTutor().getLastName();
    }

    private String customerCenterName(GroomingAppointmentEntity appointment) {
        return appointment.getDog().getCenter().getType() == CenterType.CLIENTE
                ? appointment.getDog().getCenter().getName()
                : null;
    }

    private GroomingAppointmentLocationDto toLocation(GroomingAppointmentEntity appointment) {
        return appointment.getLocation() == null
                ? null
                : GroomingAppointmentLocationDto.valueOf(appointment.getLocation());
    }

    private GroomingRequestOriginDto toOrigin(GroomingAppointmentEntity appointment) {
        return appointment.getDog().getCenter().getType() == CenterType.CLIENTE
                ? GroomingRequestOriginDto.B2B
                : GroomingRequestOriginDto.INTERNA;
    }

    private String visibleNotes(GroomingAppointmentEntity appointment) {
        if (appointment.getNotes() != null) {
            return appointment.getNotes();
        }
        if (appointment.getRequest() == null
                || appointment.getRequest().getDog() == null
                || !appointment.getRequest().getDog().getId().equals(appointment.getDog().getId())
                || appointment.getRequest().getCustomerCenter() == null
                || !appointment.getRequest().getCustomerCenter().getId()
                        .equals(appointment.getDog().getCenter().getId())) {
            return null;
        }
        return appointment.getRequest().getNotes();
    }
}
