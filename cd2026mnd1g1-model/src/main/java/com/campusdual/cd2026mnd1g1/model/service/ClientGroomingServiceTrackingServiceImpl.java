package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingTrackedServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentLocationDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentStatusDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingServiceTrackingService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentStatus;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceRecordEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingServiceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Consulta las citas B2B propias confirmadas y los servicios que constan como realizados.
 */
@Service
@Transactional(readOnly = true)
public class ClientGroomingServiceTrackingServiceImpl implements ClientGroomingServiceTrackingService {

    private final ClientDaycareAccountResolver accountResolver;
    private final GroomingAppointmentRepository appointmentRepository;
    private final GroomingServiceRecordRepository serviceRecordRepository;
    private final Clock receptionClock;

    public ClientGroomingServiceTrackingServiceImpl(
            ClientDaycareAccountResolver accountResolver,
            GroomingAppointmentRepository appointmentRepository,
            GroomingServiceRecordRepository serviceRecordRepository,
            Clock receptionClock
    ) {
        this.accountResolver = accountResolver;
        this.appointmentRepository = appointmentRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    public List<ClientGroomingTrackedServiceDto> findMyServices(String username) {
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        List<GroomingAppointmentEntity> appointments = this.appointmentRepository.findClientTrackedServices(
                client.getCenter().getId(),
                CenterType.CLIENTE,
                CenterType.PROPIA,
                GroomingAppointmentStatus.CONFIRMADA,
                GroomingAppointmentStatus.COMPLETADA,
                LocalDateTime.now(this.receptionClock)
        );
        Map<Long, GroomingServiceRecordEntity> recordsByAppointment = findCompletionRecords(appointments);
        List<ClientGroomingTrackedServiceDto> confirmed = new ArrayList<>();
        List<ClientGroomingTrackedServiceDto> completed = new ArrayList<>();
        for (GroomingAppointmentEntity appointment : appointments) {
            ClientGroomingTrackedServiceDto dto = toDto(
                    appointment,
                    recordsByAppointment.get(appointment.getId())
            );
            if (appointment.getStatus() == GroomingAppointmentStatus.CONFIRMADA) {
                confirmed.add(dto);
            } else {
                completed.add(dto);
            }
        }
        confirmed.sort(Comparator.comparing(ClientGroomingTrackedServiceDto::scheduledAt));
        completed.sort(Comparator.comparing(ClientGroomingTrackedServiceDto::completedAt).reversed());
        confirmed.addAll(completed);
        return List.copyOf(confirmed);
    }

    @Override
    public ClientGroomingTrackedServiceDto findMyService(Long appointmentId, String username) {
        validateAppointmentId(appointmentId);
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        GroomingAppointmentEntity appointment = this.appointmentRepository.findClientTrackedService(
                        appointmentId,
                        client.getCenter().getId(),
                        CenterType.CLIENTE,
                        CenterType.PROPIA,
                        GroomingAppointmentStatus.CONFIRMADA,
                        GroomingAppointmentStatus.COMPLETADA,
                        LocalDateTime.now(this.receptionClock)
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio confirmado o finalizado indicado"
                ));
        GroomingServiceRecordEntity completion = appointment.getStatus() == GroomingAppointmentStatus.COMPLETADA
                ? this.serviceRecordRepository.findByAppointment_Id(appointment.getId())
                        .orElseThrow(() -> new IllegalStateException(
                                "El servicio finalizado no tiene registro de realización"
                        ))
                : null;
        return toDto(appointment, completion);
    }

    private Map<Long, GroomingServiceRecordEntity> findCompletionRecords(
            List<GroomingAppointmentEntity> appointments
    ) {
        List<Long> completedAppointmentIds = appointments.stream()
                .filter(appointment -> appointment.getStatus() == GroomingAppointmentStatus.COMPLETADA)
                .map(GroomingAppointmentEntity::getId)
                .toList();
        if (completedAppointmentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, GroomingServiceRecordEntity> recordsByAppointment = new HashMap<>();
        for (GroomingServiceRecordEntity record
                : this.serviceRecordRepository.findAllByAppointment_IdIn(completedAppointmentIds)) {
            recordsByAppointment.put(record.getAppointment().getId(), record);
        }
        return recordsByAppointment;
    }

    private ClientGroomingTrackedServiceDto toDto(
            GroomingAppointmentEntity appointment,
            GroomingServiceRecordEntity completion
    ) {
        LocalDateTime completedAt = completion == null ? null : completion.getCompletedAt();
        return new ClientGroomingTrackedServiceDto(
                appointment.getId(),
                appointment.getDog().getId(),
                appointment.getDog().getName(),
                appointment.getServices().stream()
                        .map(service -> service.getName())
                        .sorted()
                        .toList(),
                appointment.getStartAt(),
                completedAt,
                appointment.getLocation() == null
                        ? null
                        : GroomingAppointmentLocationDto.valueOf(appointment.getLocation()),
                GroomingAppointmentStatusDto.valueOf(appointment.getStatus().name())
        );
    }

    private void validateAppointmentId(Long appointmentId) {
        if (appointmentId == null || appointmentId < 0) {
            throw new IllegalArgumentException("El identificador del servicio no es válido");
        }
    }
}
