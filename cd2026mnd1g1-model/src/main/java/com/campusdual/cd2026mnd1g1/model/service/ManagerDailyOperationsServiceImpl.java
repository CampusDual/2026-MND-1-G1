package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerBlockedActivityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerCareEventDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDayServicesDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroomingServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalAgendaDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalOptionDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerDailyOperationsService;
import com.campusdual.cd2026mnd1g1.model.entity.BlockedCommonActivityEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.CheckRecordEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CheckRecordType;
import com.campusdual.cd2026mnd1g1.model.entity.DailyRecordEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DaycareGroupEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentStatus;
import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceRecordEntity;
import com.campusdual.cd2026mnd1g1.model.entity.ReservationEntity;
import com.campusdual.cd2026mnd1g1.model.entity.ReservationStatus;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ManagerAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.exception.OperationalUserNotFoundException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.BlockedCommonActivityRepository;
import com.campusdual.cd2026mnd1g1.model.repository.CheckRecordRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DailyRecordRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DaycareGroupRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingAppointmentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroomingServiceRecordRepository;
import com.campusdual.cd2026mnd1g1.model.repository.ReservationRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Consultas de solo lectura para supervisar la operación diaria del centro.
 */
@Service
public class ManagerDailyOperationsServiceImpl implements ManagerDailyOperationsService {

    private static final String MANAGER_ROLE = "GERENTE";
    private static final String CAREGIVER_ROLE = "CUIDADOR";
    private static final String GROOMER_ROLE = "PELUQUERO";
    private static final Set<String> PROFESSIONAL_ROLES = Set.of(CAREGIVER_ROLE, GROOMER_ROLE);

    private final UserRepository userRepository;
    private final DaycareGroupRepository groupRepository;
    private final ReservationRepository reservationRepository;
    private final DailyRecordRepository dailyRecordRepository;
    private final CheckRecordRepository checkRecordRepository;
    private final GroomingAppointmentRepository appointmentRepository;
    private final GroomingServiceRecordRepository serviceRecordRepository;
    private final BlockedCommonActivityRepository blockedActivityRepository;

    public ManagerDailyOperationsServiceImpl(
            UserRepository userRepository,
            DaycareGroupRepository groupRepository,
            ReservationRepository reservationRepository,
            DailyRecordRepository dailyRecordRepository,
            CheckRecordRepository checkRecordRepository,
            GroomingAppointmentRepository appointmentRepository,
            GroomingServiceRecordRepository serviceRecordRepository,
            BlockedCommonActivityRepository blockedActivityRepository
    ) {
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.reservationRepository = reservationRepository;
        this.dailyRecordRepository = dailyRecordRepository;
        this.checkRecordRepository = checkRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.blockedActivityRepository = blockedActivityRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerProfessionalOptionDto> findProfessionals(String username, String role) {
        ManagerContext context = findManagerContext(username);
        String normalizedRole = normalizeRole(role);
        List<UserEntity> professionals = new ArrayList<>();
        if (normalizedRole == null || CAREGIVER_ROLE.equals(normalizedRole)) {
            professionals.addAll(this.userRepository
                    .findByCenter_IdAndRole_NameAndActiveTrueOrderByFirstNameAscLastNameAscIdAsc(
                            context.center().getId(), CAREGIVER_ROLE
                    ));
        }
        if (normalizedRole == null || GROOMER_ROLE.equals(normalizedRole)) {
            professionals.addAll(this.userRepository
                    .findByCenter_IdAndRole_NameAndActiveTrueOrderByFirstNameAscLastNameAscIdAsc(
                            context.center().getId(), GROOMER_ROLE
                    ));
        }

        Map<Long, DaycareGroupEntity> groupsByCaregiver = activeGroupsByCaregiver(context.center().getId());
        return professionals.stream()
                .map(user -> toProfessionalOption(user, groupsByCaregiver.get(user.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ManagerProfessionalAgendaDto findAgenda(String username, Long professionalId, LocalDate date) {
        validateDate(date);
        ManagerContext context = findManagerContext(username);
        UserEntity professional = findProfessional(context.center().getId(), professionalId);
        String role = professional.getRole().getName();
        DaycareGroupEntity group = CAREGIVER_ROLE.equals(role)
                ? this.groupRepository.findByCaregiver_IdAndCenter_IdAndActiveTrue(
                        professionalId, context.center().getId()
                ).orElse(null)
                : null;

        List<ManagerDaycareServiceDto> daycareServices = List.of();
        if (group != null && isScheduled(group, date)) {
            daycareServices = mapDaycareServices(
                    this.reservationRepository.findByDateAndGroup_IdAndDog_Center_IdAndStatusNotOrderByIdAsc(
                            date, group.getId(), context.center().getId(), ReservationStatus.CANCELADA
                    ),
                    date,
                    context.center().getId()
            );
        }

        List<ManagerGroomingServiceDto> groomingServices = List.of();
        if (GROOMER_ROLE.equals(role)) {
            List<GroomingAppointmentEntity> appointments = appointmentsForDate(context.center().getId(), date).stream()
                    .filter(appointment -> appointment.getGroomer() != null
                            && Objects.equals(appointment.getGroomer().getId(), professionalId))
                    .toList();
            groomingServices = mapGroomingServices(appointments, context.center().getId());
        }

        List<ManagerBlockedActivityDto> blockedActivities = blockedActivities(context.center().getId(), date);
        return new ManagerProfessionalAgendaDto(
                professional.getId(),
                fullName(professional),
                role,
                date,
                group == null ? null : group.getId(),
                group == null ? null : group.getName(),
                group == null || group.getShift() == null ? null : group.getShift().name(),
                group == null ? List.of() : List.copyOf(group.getDaysOfWeek()),
                daycareServices,
                groomingServices,
                blockedActivities
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ManagerDayServicesDto findDayServices(String username, LocalDate date) {
        validateDate(date);
        ManagerContext context = findManagerContext(username);
        List<ReservationEntity> reservations = this.reservationRepository
                .findByDateAndDog_Center_IdAndStatusNotOrderByIdAsc(
                        date, context.center().getId(), ReservationStatus.CANCELADA
                )
                .stream()
                .filter(reservation -> reservation.getGroup() == null
                        || Objects.equals(reservation.getGroup().getCenter().getId(), context.center().getId()))
                .toList();
        List<ManagerDaycareServiceDto> daycareServices =
                mapDaycareServices(reservations, date, context.center().getId());
        List<ManagerGroomingServiceDto> groomingServices = mapGroomingServices(
                appointmentsForDate(context.center().getId(), date),
                context.center().getId()
        );
        return new ManagerDayServicesDto(date, daycareServices, groomingServices);
    }

    @Override
    @Transactional(readOnly = true)
    public ManagerDaycareServiceDto findDaycareService(String username, Long reservationId) {
        ManagerContext context = findManagerContext(username);
        ReservationEntity reservation = this.reservationRepository.findById(reservationId)
                .filter(value -> Objects.equals(value.getDog().getCenter().getId(), context.center().getId()))
                .filter(value -> value.getStatus() != ReservationStatus.CANCELADA)
                .filter(value -> value.getGroup() == null
                        || Objects.equals(value.getGroup().getCenter().getId(), context.center().getId()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio de guardería indicado en el centro."
                ));
        return mapDaycareServices(List.of(reservation), reservation.getDate(), context.center().getId()).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public ManagerGroomingServiceDto findGroomingService(String username, Long appointmentId) {
        ManagerContext context = findManagerContext(username);
        GroomingAppointmentEntity appointment = this.appointmentRepository
                .findVisibleAppointment(appointmentId, context.center().getId(), CenterType.CLIENTE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el servicio de peluquería indicado en el centro."
                ));
        return mapGroomingServices(List.of(appointment), context.center().getId()).get(0);
    }

    private ManagerContext findManagerContext(String username) {
        if (username == null || username.isBlank()) {
            throw new OperationalUserNotFoundException("No se pudo identificar al usuario autenticado.");
        }
        UserEntity manager = this.userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new OperationalUserNotFoundException(
                        "El usuario autenticado no tiene un centro asociado."
                ));
        if (!Boolean.TRUE.equals(manager.getActive()) || manager.getRole() == null
                || !MANAGER_ROLE.equals(manager.getRole().getName())) {
            throw new OperationalUserNotFoundException("La cuenta gerente no está activa o no tiene el rol requerido.");
        }
        CenterEntity center = manager.getCenter();
        if (center == null || !Boolean.TRUE.equals(center.getActive()) || center.getType() != CenterType.PROPIA) {
            throw new ManagerAccountNotConfiguredException(
                    "La cuenta gerente no está vinculada a un centro propio activo."
            );
        }
        return new ManagerContext(center);
    }

    private UserEntity findProfessional(Long centerId, Long professionalId) {
        if (professionalId == null || professionalId < 0) {
            throw new IllegalArgumentException("El identificador del profesional no es válido.");
        }
        for (String role : PROFESSIONAL_ROLES) {
            var professional = this.userRepository.findByIdAndCenter_IdAndRole_NameAndActiveTrue(
                    professionalId, centerId, role
            );
            if (professional.isPresent()) {
                return professional.get();
            }
        }
        throw new ResourceNotFoundException("No existe el profesional indicado en el centro.");
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        if (!PROFESSIONAL_ROLES.contains(normalized)) {
            throw new IllegalArgumentException("El rol debe ser CUIDADOR o PELUQUERO.");
        }
        return normalized;
    }

    private Map<Long, DaycareGroupEntity> activeGroupsByCaregiver(Long centerId) {
        Map<Long, DaycareGroupEntity> groupsByCaregiver = new HashMap<>();
        for (DaycareGroupEntity group : this.groupRepository.findByCenter_IdAndActiveTrueOrderByNameAsc(centerId)) {
            if (group.getCaregiver() == null) {
                continue;
            }
            DaycareGroupEntity previous = groupsByCaregiver.putIfAbsent(group.getCaregiver().getId(), group);
            if (previous != null) {
                throw new IllegalStateException("Un cuidador tiene más de un grupo activo asignado.");
            }
        }
        return groupsByCaregiver;
    }

    private ManagerProfessionalOptionDto toProfessionalOption(UserEntity user, DaycareGroupEntity group) {
        return new ManagerProfessionalOptionDto(
                user.getId(),
                fullName(user),
                user.getRole().getName(),
                group == null ? null : group.getId(),
                group == null ? null : group.getName(),
                group == null || group.getShift() == null ? null : group.getShift().name(),
                group == null ? List.of() : List.copyOf(group.getDaysOfWeek())
        );
    }

    private boolean isScheduled(DaycareGroupEntity group, LocalDate date) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        return dayOfWeek <= 6 && group.getDaysOfWeek().contains(dayOfWeek);
    }

    private List<ManagerDaycareServiceDto> mapDaycareServices(
            List<ReservationEntity> reservations,
            LocalDate date,
            Long centerId
    ) {
        if (reservations.isEmpty()) {
            return List.of();
        }
        List<Long> reservationIds = reservations.stream().map(ReservationEntity::getId).toList();
        Map<Long, List<ManagerCareEventDto>> careEvents = careEvents(reservationIds, date);
        Map<Long, PresenceTimes> presenceTimes = presenceTimes(reservationIds, date);
        return reservations.stream()
                .sorted(Comparator.comparing(ReservationEntity::getId))
                .map(reservation -> mapDaycareService(
                        reservation,
                        centerId,
                        careEvents.getOrDefault(reservation.getId(), List.of()),
                        presenceTimes.getOrDefault(reservation.getId(), new PresenceTimes(null, null))
                ))
                .toList();
    }

    private ManagerDaycareServiceDto mapDaycareService(
            ReservationEntity reservation,
            Long centerId,
            List<ManagerCareEventDto> careEvents,
            PresenceTimes presence
    ) {
        DaycareGroupEntity group = reservation.getGroup();
        UserEntity caregiver = group == null ? null : group.getCaregiver();
        if (group != null && !Objects.equals(group.getCenter().getId(), centerId)) {
            throw new ResourceNotFoundException("No existe el servicio de guardería indicado en el centro.");
        }
        if (!Objects.equals(reservation.getDog().getCenter().getId(), centerId)) {
            throw new ResourceNotFoundException("No existe el servicio de guardería indicado en el centro.");
        }
        if (caregiver != null && (!Objects.equals(caregiver.getCenter().getId(), centerId)
                || !CAREGIVER_ROLE.equals(caregiver.getRole().getName()))) {
            caregiver = null;
        }
        return new ManagerDaycareServiceDto(
                reservation.getId(),
                reservation.getDog().getId(),
                reservation.getDog().getName(),
                reservation.getDate(),
                reservation.getModality().name(),
                reservation.getStatus().name(),
                group == null ? null : group.getId(),
                group == null ? null : group.getName(),
                caregiver == null ? null : caregiver.getId(),
                caregiver == null ? null : fullName(caregiver),
                group == null || group.getShift() == null ? null : group.getShift().name(),
                group == null ? List.of() : List.copyOf(group.getDaysOfWeek()),
                presence.arrivalAt(),
                presence.departureAt(),
                careEvents
        );
    }

    private Map<Long, List<ManagerCareEventDto>> careEvents(List<Long> reservationIds, LocalDate date) {
        Map<Long, List<ManagerCareEventDto>> events = new HashMap<>();
        for (DailyRecordEntity record :
                this.dailyRecordRepository.findByReservation_IdInOrderByReservation_IdAscOccurredAtAscIdAsc(
                        reservationIds
                )) {
            if (record.getOccurredAt().toLocalDate().equals(date)) {
                events.computeIfAbsent(record.getReservation().getId(), ignored -> new ArrayList<>())
                        .add(new ManagerCareEventDto(record.getType().name(), record.getOccurredAt()));
            }
        }
        return events;
    }

    private Map<Long, PresenceTimes> presenceTimes(List<Long> reservationIds, LocalDate date) {
        Map<Long, PresenceTimes> times = new HashMap<>();
        for (CheckRecordEntity record :
                this.checkRecordRepository.findByReservation_IdInOrderByReservation_IdAscOccurredAtAscIdAsc(
                        reservationIds
                )) {
            if (!record.getOccurredAt().toLocalDate().equals(date)) {
                continue;
            }
            Long reservationId = record.getReservation().getId();
            PresenceTimes previous = times.getOrDefault(reservationId, new PresenceTimes(null, null));
            if (record.getType() == CheckRecordType.ENTRADA) {
                times.put(reservationId, new PresenceTimes(record.getOccurredAt(), previous.departureAt()));
            } else {
                times.put(reservationId, new PresenceTimes(previous.arrivalAt(), record.getOccurredAt()));
            }
        }
        return times;
    }

    private List<GroomingAppointmentEntity> appointmentsForDate(Long centerId, LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.plusDays(1).atStartOfDay();
        Page<GroomingAppointmentEntity> appointments = this.appointmentRepository.findVisibleAppointments(
                centerId,
                CenterType.CLIENTE,
                null,
                null,
                from,
                to,
                Pageable.unpaged()
        );
        return appointments.getContent();
    }

    private Map<Long, GroomingServiceRecordEntity> serviceRecords(List<GroomingAppointmentEntity> appointments) {
        if (appointments.isEmpty()) {
            return Map.of();
        }
        List<Long> appointmentIds = appointments.stream().map(GroomingAppointmentEntity::getId).toList();
        return this.serviceRecordRepository.findAllByAppointment_IdIn(appointmentIds).stream()
                .collect(Collectors.toMap(record -> record.getAppointment().getId(), Function.identity()));
    }

    private ManagerGroomingServiceDto mapGroomingService(
            GroomingAppointmentEntity appointment,
            Long centerId,
            GroomingServiceRecordEntity record,
            List<String> serviceNames
    ) {
        boolean completed = appointment.getStatus() == GroomingAppointmentStatus.COMPLETADA
                && record != null
                && appointment.getGroomer() != null
                && record.getGroomer() != null
                && Objects.equals(record.getGroomer().getId(), appointment.getGroomer().getId())
                && Objects.equals(record.getGroomer().getCenter().getId(), centerId);
        String origin = appointment.getDog().getCenter().getType() == CenterType.PROPIA
                ? "GUARDERIA_INTERNA"
                : "GUARDERIA_CLIENTE_B2B";
        return new ManagerGroomingServiceDto(
                appointment.getId(),
                appointment.getDog().getId(),
                appointment.getDog().getName(),
                appointment.getGroomer() == null ? null : appointment.getGroomer().getId(),
                appointment.getGroomer() == null ? null : fullName(appointment.getGroomer()),
                appointment.getStartAt().toLocalDate(),
                appointment.getStartAt().toLocalTime(),
                appointment.getDurationMinutes(),
                serviceNames,
                appointment.getLocation(),
                appointment.getStatus().name(),
                origin,
                completed ? record.getCompletedAt() : null,
                completed ? record.getObservations() : null
        );
    }

    private List<ManagerGroomingServiceDto> mapGroomingServices(
            List<GroomingAppointmentEntity> appointments,
            Long centerId
    ) {
        if (appointments.isEmpty()) {
            return List.of();
        }
        Map<Long, GroomingServiceRecordEntity> records = serviceRecords(appointments);
        List<Long> appointmentIds = appointments.stream().map(GroomingAppointmentEntity::getId).toList();
        Map<Long, List<String>> serviceNames = this.appointmentRepository.findServiceNames(appointmentIds, centerId)
                .stream()
                .collect(Collectors.groupingBy(
                        projection -> projection.getAppointmentId(),
                        Collectors.mapping(projection -> projection.getServiceName(), Collectors.toList())
                ));
        return appointments.stream()
                .map(appointment -> mapGroomingService(
                        appointment,
                        centerId,
                        records.get(appointment.getId()),
                        serviceNames.getOrDefault(appointment.getId(), List.of())
                ))
                .toList();
    }

    private List<ManagerBlockedActivityDto> blockedActivities(Long centerId, LocalDate date) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        if (dayOfWeek > 6) {
            return List.of();
        }
        return this.blockedActivityRepository
                .findByCenter_IdAndActiveTrueAndDaysOfWeekContainingOrderByStartTimeAsc(centerId, dayOfWeek)
                .stream()
                .map(activity -> new ManagerBlockedActivityDto(
                        activity.getId(),
                        activity.getReason(),
                        activity.getStartTime(),
                        activity.getEndTime()
                ))
                .toList();
    }

    private String fullName(UserEntity user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    private void validateDate(LocalDate date) {
        if (date == null || date.equals(LocalDate.MAX)) {
            throw new IllegalArgumentException("La fecha consultada no es válida.");
        }
    }

    private record ManagerContext(CenterEntity center) {
    }

    private record PresenceTimes(LocalDateTime arrivalAt, LocalDateTime departureAt) {
    }
}
