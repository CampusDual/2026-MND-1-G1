package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingAppointmentDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationCountDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationDto;
import com.campusdual.cd2026mnd1g1.api.dto.ClientGroomingNotificationTypeDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingAppointmentStatusDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingRequestStatusDto;
import com.campusdual.cd2026mnd1g1.api.service.ClientGroomingNotificationService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.ClientGroomingNotificationEntity;
import com.campusdual.cd2026mnd1g1.model.entity.ClientGroomingNotificationType;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingRequestEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingRequestStatus;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.ClientGroomingNotificationRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Gestiona avisos in-app de confirmación y rechazo de solicitudes B2B.
 */
@Service
@Transactional(readOnly = true)
public class ClientGroomingNotificationServiceImpl
        implements ClientGroomingNotificationService, ClientGroomingNotificationRecorder {

    private final ClientDaycareAccountResolver accountResolver;
    private final ClientGroomingNotificationRepository notificationRepository;
    private final GroomingAppointmentRepository appointmentRepository;
    private final Clock receptionClock;

    public ClientGroomingNotificationServiceImpl(
            ClientDaycareAccountResolver accountResolver,
            ClientGroomingNotificationRepository notificationRepository,
            GroomingAppointmentRepository appointmentRepository,
            Clock receptionClock
    ) {
        this.accountResolver = accountResolver;
        this.notificationRepository = notificationRepository;
        this.appointmentRepository = appointmentRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    public List<ClientGroomingNotificationDto> findMyNotifications(String username) {
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        return this.notificationRepository.findAllForClientCenter(client.getCenter().getId()).stream()
                .map(this::toNotificationDto)
                .toList();
    }

    @Override
    public ClientGroomingNotificationCountDto countMyUnreadNotifications(String username) {
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        return new ClientGroomingNotificationCountDto(
                this.notificationRepository.countUnreadForClientCenter(client.getCenter().getId())
        );
    }

    @Override
    public ClientGroomingNotificationDetailDto findMyNotification(Long notificationId, String username) {
        validateNotificationId(notificationId);
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        ClientGroomingNotificationEntity notification = this.notificationRepository.findVisibleNotification(
                        notificationId,
                        client.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("El aviso no está disponible"));
        return toDetailDto(notification);
    }

    @Override
    @Transactional
    public void markMyNotificationAsRead(Long notificationId, String username) {
        validateNotificationId(notificationId);
        UserEntity client = this.accountResolver.findAuthenticatedClient(username);
        ClientGroomingNotificationEntity notification =
                this.notificationRepository.findVisibleNotificationForUpdate(
                                notificationId,
                                client.getCenter().getId()
                        )
                        .orElseThrow(() -> new ResourceNotFoundException("El aviso no está disponible"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now(this.receptionClock));
            this.notificationRepository.saveAndFlush(notification);
        }
    }

    @Override
    @Transactional
    public void recordTransition(GroomingRequestEntity request) {
        if (request == null || request.getId() == null || request.getStatus() == null
                || request.getCustomerCenter() == null || request.getDog() == null
                || request.getDog().getCenter() == null
                || request.getDog().getCenter().getType() != CenterType.CLIENTE
                || !Objects.equals(request.getCustomerCenter().getId(), request.getDog().getCenter().getId())) {
            throw new IllegalStateException("La solicitud no tiene una relación B2B válida para notificar");
        }
        ClientGroomingNotificationType notificationType = switch (request.getStatus()) {
            case CONFIRMADA -> ClientGroomingNotificationType.CONFIRMACION;
            case RECHAZADA -> ClientGroomingNotificationType.RECHAZO;
            default -> throw new IllegalStateException("La transición no genera un aviso B2B");
        };
        ClientGroomingNotificationEntity notification = new ClientGroomingNotificationEntity();
        notification.setRequest(request);
        notification.setType(notificationType);
        notification.setCreatedAt(LocalDateTime.now(this.receptionClock));
        this.notificationRepository.saveAndFlush(notification);
    }

    private ClientGroomingNotificationDto toNotificationDto(ClientGroomingNotificationEntity notification) {
        GroomingRequestEntity request = notification.getRequest();
        return new ClientGroomingNotificationDto(
                notification.getId(),
                notification.getCreatedAt(),
                toTypeDto(notification.getType()),
                request.getDog().getName(),
                serviceNames(request),
                notification.getReadAt() != null
        );
    }

    private ClientGroomingNotificationDetailDto toDetailDto(ClientGroomingNotificationEntity notification) {
        GroomingRequestEntity request = notification.getRequest();
        List<ClientGroomingAppointmentDto> appointments = this.appointmentRepository
                .findLinkedClientAppointments(List.of(request.getId()))
                .stream()
                .filter(appointment -> isAppointmentLinkedToRequest(appointment, request))
                .map(appointment -> new ClientGroomingAppointmentDto(
                        appointment.getStartAt().toLocalDate(),
                        appointment.getStartAt().toLocalTime(),
                        GroomingAppointmentStatusDto.valueOf(appointment.getStatus().name())
                ))
                .toList();
        GroomingRequestStatusDto resultStatus = notification.getType() == ClientGroomingNotificationType.CONFIRMACION
                ? GroomingRequestStatusDto.CONFIRMADA
                : GroomingRequestStatusDto.RECHAZADA;
        return new ClientGroomingNotificationDetailDto(
                notification.getId(),
                request.getId(),
                notification.getCreatedAt(),
                toTypeDto(notification.getType()),
                request.getDog().getName(),
                serviceNames(request),
                resultStatus,
                notification.getReadAt() != null,
                appointments
        );
    }

    private boolean isAppointmentLinkedToRequest(
            GroomingAppointmentEntity appointment,
            GroomingRequestEntity request
    ) {
        return appointment.getRequest() != null
                && appointment.getDog() != null
                && Objects.equals(appointment.getRequest().getId(), request.getId())
                && Objects.equals(appointment.getDog().getId(), request.getDog().getId());
    }

    private List<String> serviceNames(GroomingRequestEntity request) {
        return request.getServices().stream()
                .map(GroomingServiceEntity::getName)
                .sorted()
                .toList();
    }

    private ClientGroomingNotificationTypeDto toTypeDto(ClientGroomingNotificationType type) {
        return ClientGroomingNotificationTypeDto.valueOf(type.name());
    }

    private void validateNotificationId(Long notificationId) {
        if (notificationId == null || notificationId < 1) {
            throw new IllegalArgumentException("El identificador del aviso no es válido");
        }
    }
}
