package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerCapacityChangeDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupCapacityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroupOccupancyDto;
import com.campusdual.cd2026mnd1g1.api.dto.UpdateManagerGroupCapacityRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerCapacityService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.DaycareGroupEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroupCapacityChangeEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ManagerAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.exception.OperationalUserNotFoundException;
import com.campusdual.cd2026mnd1g1.model.exception.ReservationDateNotAllowedException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.DaycareGroupRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroupCapacityChangeRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Gestiona la consulta de ocupación y el aforo de los grupos de un centro.
 */
@Service
@Transactional
public class ManagerCapacityServiceImpl implements ManagerCapacityService {

    private final UserRepository userRepository;
    private final DaycareGroupRepository groupRepository;
    private final GroupCapacityChangeRepository capacityChangeRepository;
    private final ReservationCapacityService capacityService;
    private final Clock receptionClock;

    public ManagerCapacityServiceImpl(
            UserRepository userRepository,
            DaycareGroupRepository groupRepository,
            GroupCapacityChangeRepository capacityChangeRepository,
            ReservationCapacityService capacityService,
            Clock receptionClock
    ) {
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.capacityChangeRepository = capacityChangeRepository;
        this.capacityService = capacityService;
        this.receptionClock = receptionClock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerGroupOccupancyDto> findOccupancy(LocalDate date, String username) {
        validateAllowedDate(date);
        UserEntity manager = findActiveManager(username);
        return this.groupRepository.findByCenter_IdOrderByNameAsc(manager.getCenter().getId()).stream()
                .map(group -> toOccupancy(date, group))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerGroupCapacityDto> findGroupCapacities(String username) {
        UserEntity manager = findActiveManager(username);
        return this.groupRepository.findByCenter_IdOrderByNameAsc(manager.getCenter().getId()).stream()
                .map(this::toCapacity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerCapacityChangeDto> findCapacityChanges(String username) {
        UserEntity manager = findActiveManager(username);
        return this.capacityChangeRepository
                .findByGroup_Center_IdOrderByChangedAtDescIdDesc(manager.getCenter().getId())
                .stream()
                .map(this::toCapacityChange)
                .toList();
    }

    @Override
    public ManagerGroupCapacityDto updateGroupCapacity(
            Long groupId,
            UpdateManagerGroupCapacityRequestDto request,
            String username
    ) {
        validatePositiveId(groupId);
        if (request == null || request.capacityMax() == null) {
            throw new IllegalArgumentException("El aforo debe ser un número entero positivo.");
        }
        BigDecimal requestedCapacity = request.capacityMax();
        int newCapacity;
        try {
            newCapacity = requestedCapacity.intValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("El aforo debe ser un número entero positivo.");
        }
        if (newCapacity <= 0) {
            throw new IllegalArgumentException("El aforo debe ser un número entero positivo.");
        }

        UserEntity manager = findActiveManager(username);
        Long centerId = manager.getCenter().getId();
        DaycareGroupEntity group = this.groupRepository.findByIdAndCenterIdForUpdate(groupId, centerId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el grupo indicado en el centro."));
        int previousCapacity = group.getMaxCapacity();
        if (previousCapacity == newCapacity) {
            return toCapacity(group);
        }

        group.setMaxCapacity(newCapacity);
        this.groupRepository.save(group);

        GroupCapacityChangeEntity change = new GroupCapacityChangeEntity();
        change.setGroup(group);
        change.setPreviousCapacity(previousCapacity);
        change.setNewCapacity(newCapacity);
        change.setChangedBy(manager);
        change.setChangedAt(LocalDateTime.now(this.receptionClock));
        this.capacityChangeRepository.save(change);
        return toCapacity(group);
    }

    private ManagerGroupOccupancyDto toOccupancy(LocalDate date, DaycareGroupEntity group) {
        ReservationCapacitySnapshot snapshot = this.capacityService.findSnapshot(group.getId(), date);
        int capacity = group.getMaxCapacity();
        return new ManagerGroupOccupancyDto(
                date,
                group.getId(),
                group.getName(),
                capacity,
                snapshot.morningOccupied(),
                Math.max(0, capacity - snapshot.morningOccupied()),
                percentage(snapshot.morningOccupied(), capacity),
                snapshot.afternoonOccupied(),
                Math.max(0, capacity - snapshot.afternoonOccupied()),
                percentage(snapshot.afternoonOccupied(), capacity)
        );
    }

    private ManagerGroupCapacityDto toCapacity(DaycareGroupEntity group) {
        return new ManagerGroupCapacityDto(group.getId(), group.getName(), group.getMaxCapacity());
    }

    private ManagerCapacityChangeDto toCapacityChange(GroupCapacityChangeEntity change) {
        UserEntity changedBy = change.getChangedBy();
        return new ManagerCapacityChangeDto(
                change.getId(),
                change.getGroup().getId(),
                change.getGroup().getName(),
                change.getPreviousCapacity(),
                change.getNewCapacity(),
                changedBy.getFirstName() + " " + changedBy.getLastName(),
                change.getChangedAt()
        );
    }

    private double percentage(long occupied, int capacity) {
        return Math.round(occupied * 1000.0 / capacity) / 10.0;
    }

    private UserEntity findActiveManager(String username) {
        if (username == null || username.isBlank()) {
            throw new OperationalUserNotFoundException("No se pudo identificar al usuario autenticado.");
        }
        UserEntity user = this.userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new OperationalUserNotFoundException(
                        "El usuario autenticado no tiene un centro asociado."
                ));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new OperationalUserNotFoundException("La cuenta gerente está desactivada.");
        }
        if (user.getCenter() == null
                || !Boolean.TRUE.equals(user.getCenter().getActive())
                || user.getCenter().getType() != CenterType.PROPIA) {
            throw new ManagerAccountNotConfiguredException(
                    "La cuenta gerente no está vinculada a un centro propio activo."
            );
        }
        return user;
    }

    private void validateAllowedDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("La fecha es obligatoria.");
        }
        if (date.isBefore(LocalDate.now(this.receptionClock))
                || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ReservationDateNotAllowedException(
                    "La consulta está disponible para fechas reservables de hoy o posteriores, excepto domingos."
            );
        }
    }

    private void validatePositiveId(Long groupId) {
        if (groupId == null || groupId < 0) {
            throw new IllegalArgumentException("El identificador del grupo no puede ser negativo.");
        }
    }
}
