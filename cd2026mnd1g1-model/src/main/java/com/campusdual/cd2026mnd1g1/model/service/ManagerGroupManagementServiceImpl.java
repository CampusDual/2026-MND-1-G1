package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.BlockedCommonActivityDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerCaregiverOptionDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareGroupDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveBlockedCommonActivityRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.SaveManagerDaycareGroupRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerGroupManagementService;
import com.campusdual.cd2026mnd1g1.model.entity.BlockedCommonActivityAuditEntity;
import com.campusdual.cd2026mnd1g1.model.entity.BlockedCommonActivityEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.DaycareGroupEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DaycareShift;
import com.campusdual.cd2026mnd1g1.model.entity.GroupCapacityChangeEntity;
import com.campusdual.cd2026mnd1g1.model.entity.GroupManagementAuditEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ManagerAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.exception.OperationalUserNotFoundException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.BlockedCommonActivityAuditRepository;
import com.campusdual.cd2026mnd1g1.model.repository.BlockedCommonActivityRepository;
import com.campusdual.cd2026mnd1g1.model.repository.CenterRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DaycareGroupRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroupCapacityChangeRepository;
import com.campusdual.cd2026mnd1g1.model.repository.GroupManagementAuditRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Organiza grupos, asignaciones permanentes de cuidadores y bloqueos recurrentes.
 */
@Service
@Transactional
public class ManagerGroupManagementServiceImpl implements ManagerGroupManagementService {

    private static final String CAREGIVER_ROLE = "CUIDADOR";
    private static final int MAX_REASON_LENGTH = 300;

    private final UserRepository userRepository;
    private final CenterRepository centerRepository;
    private final DaycareGroupRepository groupRepository;
    private final GroupCapacityChangeRepository capacityChangeRepository;
    private final GroupManagementAuditRepository groupAuditRepository;
    private final BlockedCommonActivityRepository blockedActivityRepository;
    private final BlockedCommonActivityAuditRepository blockedActivityAuditRepository;
    private final Clock receptionClock;

    public ManagerGroupManagementServiceImpl(
            UserRepository userRepository,
            CenterRepository centerRepository,
            DaycareGroupRepository groupRepository,
            GroupCapacityChangeRepository capacityChangeRepository,
            GroupManagementAuditRepository groupAuditRepository,
            BlockedCommonActivityRepository blockedActivityRepository,
            BlockedCommonActivityAuditRepository blockedActivityAuditRepository,
            Clock receptionClock
    ) {
        this.userRepository = userRepository;
        this.centerRepository = centerRepository;
        this.groupRepository = groupRepository;
        this.capacityChangeRepository = capacityChangeRepository;
        this.groupAuditRepository = groupAuditRepository;
        this.blockedActivityRepository = blockedActivityRepository;
        this.blockedActivityAuditRepository = blockedActivityAuditRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerDaycareGroupDto> findGroups(String username) {
        UserEntity manager = findActiveManager(username);
        return this.groupRepository.findByCenter_IdOrderByNameAsc(manager.getCenter().getId()).stream()
                .map(this::toGroupDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ManagerCaregiverOptionDto> findCaregivers(String username) {
        UserEntity manager = findActiveManager(username);
        List<DaycareGroupEntity> groups =
                this.groupRepository.findByCenter_IdOrderByNameAsc(manager.getCenter().getId());
        return this.userRepository.findByCenter_IdAndRole_NameAndActiveTrueOrderByFirstNameAscLastNameAscIdAsc(
                        manager.getCenter().getId(),
                        CAREGIVER_ROLE
                ).stream()
                .map(caregiver -> toCaregiverOption(caregiver, groups))
                .toList();
    }

    @Override
    public ManagerDaycareGroupDto createGroup(SaveManagerDaycareGroupRequestDto request, String username) {
        GroupValues values = validateGroupRequest(request);
        UserEntity manager = findActiveManager(username);
        DaycareGroupEntity group = new DaycareGroupEntity();
        group.setCenter(manager.getCenter());
        group.setName(values.name());
        group.setRoom(values.room());
        group.setShift(values.shift());
        group.setDaysOfWeek(values.daysOfWeek());
        group.setMaxCapacity(values.capacityMax());
        group.setActive(true);
        DaycareGroupEntity saved = this.groupRepository.saveAndFlush(group);
        recordGroupAudit(saved, null, manager, "CREATED");
        return toGroupDto(saved);
    }

    @Override
    public ManagerDaycareGroupDto updateGroup(
            Long groupId,
            SaveManagerDaycareGroupRequestDto request,
            String username
    ) {
        validateIdentifier(groupId, "grupo");
        GroupValues values = validateGroupRequest(request);
        UserEntity manager = findActiveManager(username);
        DaycareGroupEntity group = findGroupForUpdate(groupId, manager.getCenter().getId());
        if (!Boolean.TRUE.equals(group.getActive())) {
            throw new ResourceNotFoundException("No existe un grupo activo con ese identificador.");
        }

        GroupSnapshot previous = snapshot(group);
        group.setName(values.name());
        group.setRoom(values.room());
        group.setShift(values.shift());
        group.setDaysOfWeek(values.daysOfWeek());
        group.setMaxCapacity(values.capacityMax());
        DaycareGroupEntity saved = this.groupRepository.saveAndFlush(group);
        GroupSnapshot current = snapshot(saved);
        if (!previous.equals(current)) {
            if (!Objects.equals(previous.capacityMax(), current.capacityMax())) {
                recordCapacityChange(saved, previous.capacityMax(), current.capacityMax(), manager);
            }
            recordGroupAudit(saved, previous, manager, "UPDATED");
        }
        return toGroupDto(saved);
    }

    @Override
    public void deactivateGroup(Long groupId, String username) {
        validateIdentifier(groupId, "grupo");
        UserEntity manager = findActiveManager(username);
        DaycareGroupEntity group = findGroupForUpdate(groupId, manager.getCenter().getId());
        if (!Boolean.TRUE.equals(group.getActive())) {
            return;
        }
        GroupSnapshot previous = snapshot(group);
        group.setActive(false);
        DaycareGroupEntity saved = this.groupRepository.saveAndFlush(group);
        recordGroupAudit(saved, previous, manager, "DEACTIVATED");
    }

    @Override
    public ManagerDaycareGroupDto assignCaregiver(Long groupId, Long caregiverId, String username) {
        validateIdentifier(groupId, "grupo");
        if (caregiverId != null) {
            validateIdentifier(caregiverId, "cuidador");
        }
        UserEntity manager = findActiveManager(username);
        Long centerId = manager.getCenter().getId();
        DaycareGroupEntity target = findGroupForUpdate(groupId, centerId);
        if (!Boolean.TRUE.equals(target.getActive())) {
            throw new ResourceNotFoundException("No existe un grupo activo con ese identificador.");
        }
        Long previousTargetCaregiverId = caregiverId(target);
        if (Objects.equals(previousTargetCaregiverId, caregiverId)) {
            return toGroupDto(target);
        }

        UserEntity caregiver = caregiverId == null
                ? null
                : this.userRepository.findActiveByIdAndCenterAndRoleForUpdate(
                        caregiverId,
                        centerId,
                        CAREGIVER_ROLE
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un cuidador activo con ese identificador en el centro."
                ));

        if (caregiver != null) {
            DaycareGroupEntity previousGroup = this.groupRepository
                    .findByCaregiver_IdAndCenter_Id(caregiver.getId(), centerId)
                    .orElse(null);
            if (previousGroup != null && !previousGroup.getId().equals(target.getId())) {
                DaycareGroupEntity lockedPreviousGroup = findGroupForUpdate(previousGroup.getId(), centerId);
                GroupSnapshot previous = snapshot(lockedPreviousGroup);
                lockedPreviousGroup.setCaregiver(null);
                DaycareGroupEntity savedPrevious = this.groupRepository.saveAndFlush(lockedPreviousGroup);
                recordGroupAudit(savedPrevious, previous, manager, "CAREGIVER_UNASSIGNED");
            }
        }

        GroupSnapshot previousTarget = snapshot(target);
        target.setCaregiver(caregiver);
        DaycareGroupEntity savedTarget = this.groupRepository.saveAndFlush(target);
        recordGroupAudit(savedTarget, previousTarget, manager,
                caregiver == null ? "CAREGIVER_UNASSIGNED" : "CAREGIVER_ASSIGNED");
        return toGroupDto(savedTarget);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlockedCommonActivityDto> findBlockedActivities(String username) {
        UserEntity manager = findActiveManager(username);
        return this.blockedActivityRepository
                .findByCenter_IdAndActiveTrueOrderByStartTimeAscIdAsc(manager.getCenter().getId())
                .stream()
                .map(this::toBlockedActivityDto)
                .toList();
    }

    @Override
    public BlockedCommonActivityDto createBlockedActivity(
            SaveBlockedCommonActivityRequestDto request,
            String username
    ) {
        BlockedValues values = validateBlockedActivityRequest(request);
        UserEntity manager = findActiveManager(username);
        CenterEntity center = lockCenter(manager.getCenter().getId());
        LocalDateTime now = LocalDateTime.now(this.receptionClock);
        BlockedCommonActivityEntity slot = new BlockedCommonActivityEntity();
        slot.setCenter(center);
        slot.setDaysOfWeek(values.daysOfWeek());
        slot.setStartTime(values.startTime());
        slot.setEndTime(values.endTime());
        slot.setReason(values.reason());
        slot.setActive(true);
        slot.setCreatedBy(manager);
        slot.setCreatedAt(now);
        slot.setUpdatedBy(manager);
        slot.setUpdatedAt(now);
        BlockedCommonActivityEntity saved = this.blockedActivityRepository.saveAndFlush(slot);
        recordBlockedAudit(saved, null, manager, "CREATED");
        return toBlockedActivityDto(saved);
    }

    @Override
    public BlockedCommonActivityDto updateBlockedActivity(
            Long slotId,
            SaveBlockedCommonActivityRequestDto request,
            String username
    ) {
        validateIdentifier(slotId, "franja");
        BlockedValues values = validateBlockedActivityRequest(request);
        UserEntity manager = findActiveManager(username);
        Long centerId = manager.getCenter().getId();
        lockCenter(centerId);
        BlockedCommonActivityEntity slot = findBlockedActivityForUpdate(slotId, centerId);
        if (!Boolean.TRUE.equals(slot.getActive())) {
            throw new ResourceNotFoundException("No existe una franja activa con ese identificador.");
        }
        BlockedSnapshot previous = snapshot(slot);
        slot.setDaysOfWeek(values.daysOfWeek());
        slot.setStartTime(values.startTime());
        slot.setEndTime(values.endTime());
        slot.setReason(values.reason());
        slot.setUpdatedBy(manager);
        slot.setUpdatedAt(LocalDateTime.now(this.receptionClock));
        BlockedCommonActivityEntity saved = this.blockedActivityRepository.saveAndFlush(slot);
        if (!previous.equals(snapshot(saved))) {
            recordBlockedAudit(saved, previous, manager, "UPDATED");
        }
        return toBlockedActivityDto(saved);
    }

    @Override
    public void deactivateBlockedActivity(Long slotId, String username) {
        validateIdentifier(slotId, "franja");
        UserEntity manager = findActiveManager(username);
        Long centerId = manager.getCenter().getId();
        lockCenter(centerId);
        BlockedCommonActivityEntity slot = findBlockedActivityForUpdate(slotId, centerId);
        if (!Boolean.TRUE.equals(slot.getActive())) {
            return;
        }
        BlockedSnapshot previous = snapshot(slot);
        slot.setActive(false);
        slot.setUpdatedBy(manager);
        slot.setUpdatedAt(LocalDateTime.now(this.receptionClock));
        BlockedCommonActivityEntity saved = this.blockedActivityRepository.saveAndFlush(slot);
        recordBlockedAudit(saved, previous, manager, "DEACTIVATED");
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

    private CenterEntity lockCenter(Long centerId) {
        return this.centerRepository.findByIdForUpdate(centerId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el centro del gerente."));
    }

    private DaycareGroupEntity findGroupForUpdate(Long groupId, Long centerId) {
        return this.groupRepository.findByIdAndCenterIdForUpdate(groupId, centerId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el grupo indicado en el centro."));
    }

    private BlockedCommonActivityEntity findBlockedActivityForUpdate(Long slotId, Long centerId) {
        return this.blockedActivityRepository.findByIdAndCenterIdForUpdate(slotId, centerId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la franja indicada en el centro."));
    }

    private GroupValues validateGroupRequest(SaveManagerDaycareGroupRequestDto request) {
        if (request == null || request.name() == null || request.name().isBlank()
                || request.name().trim().length() > 120
                || request.room() != null && request.room().trim().length() > 120
                || request.capacityMax() == null || request.capacityMax() <= 0) {
            throw new IllegalArgumentException("Nombre, turno, días y aforo positivo son obligatorios.");
        }
        DaycareShift shift;
        try {
            shift = DaycareShift.valueOf(request.shift());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new IllegalArgumentException("El turno debe ser MANANA o TARDE.");
        }
        List<Integer> days = validateDays(request.daysOfWeek(), "grupo");
        return new GroupValues(
                request.name().trim(),
                normalizeOptional(request.room()),
                shift,
                days,
                request.capacityMax()
        );
    }

    private BlockedValues validateBlockedActivityRequest(SaveBlockedCommonActivityRequestDto request) {
        if (request == null || request.startTime() == null || request.endTime() == null
                || request.reason() == null || request.reason().isBlank()
                || request.reason().trim().length() > MAX_REASON_LENGTH
                || !request.startTime().isBefore(request.endTime())) {
            throw new IllegalArgumentException(
                    "La franja requiere días, un motivo de hasta 300 caracteres y una hora final posterior a la inicial."
            );
        }
        return new BlockedValues(
                validateDays(request.daysOfWeek(), "franja"),
                request.startTime(),
                request.endTime(),
                request.reason().trim()
        );
    }

    private List<Integer> validateDays(List<Integer> days, String entityName) {
        if (days == null || days.isEmpty()
                || days.stream().anyMatch(day -> day == null || day < 1 || day > 6)
                || Set.copyOf(days).size() != days.size()) {
            throw new IllegalArgumentException(
                    "Los días de " + entityName + " deben ser únicos y estar entre lunes y sábado (1–6)."
            );
        }
        return days.stream().sorted().toList();
    }

    private void recordCapacityChange(
            DaycareGroupEntity group,
            Integer previousCapacity,
            Integer newCapacity,
            UserEntity manager
    ) {
        GroupCapacityChangeEntity change = new GroupCapacityChangeEntity();
        change.setGroup(group);
        change.setPreviousCapacity(previousCapacity);
        change.setNewCapacity(newCapacity);
        change.setChangedBy(manager);
        change.setChangedAt(LocalDateTime.now(this.receptionClock));
        this.capacityChangeRepository.save(change);
    }

    private void recordGroupAudit(
            DaycareGroupEntity group,
            GroupSnapshot previous,
            UserEntity manager,
            String action
    ) {
        GroupManagementAuditEntity audit = new GroupManagementAuditEntity();
        audit.setGroup(group);
        audit.setAction(action);
        audit.setPreviousName(previous == null ? null : previous.name());
        audit.setNewName(group.getName());
        audit.setPreviousRoom(previous == null ? null : previous.room());
        audit.setNewRoom(group.getRoom());
        audit.setPreviousShift(previous == null ? null : previous.shift());
        audit.setNewShift(group.getShift() == null ? null : group.getShift().name());
        audit.setPreviousDays(previous == null ? null : previous.days());
        audit.setNewDays(daysToString(group.getDaysOfWeek()));
        audit.setPreviousCapacity(previous == null ? null : previous.capacityMax());
        audit.setNewCapacity(group.getMaxCapacity());
        audit.setPreviousCaregiverId(previous == null ? null : previous.caregiverId());
        audit.setNewCaregiverId(caregiverId(group));
        audit.setPreviousActive(previous == null ? null : previous.active());
        audit.setNewActive(group.getActive());
        audit.setChangedBy(manager);
        audit.setChangedAt(LocalDateTime.now(this.receptionClock));
        this.groupAuditRepository.save(audit);
    }

    private void recordBlockedAudit(
            BlockedCommonActivityEntity slot,
            BlockedSnapshot previous,
            UserEntity manager,
            String action
    ) {
        BlockedCommonActivityAuditEntity audit = new BlockedCommonActivityAuditEntity();
        audit.setSlot(slot);
        audit.setAction(action);
        audit.setPreviousStartTime(previous == null ? null : previous.startTime());
        audit.setNewStartTime(slot.getStartTime());
        audit.setPreviousEndTime(previous == null ? null : previous.endTime());
        audit.setNewEndTime(slot.getEndTime());
        audit.setPreviousDays(previous == null ? null : previous.days());
        audit.setNewDays(daysToString(slot.getDaysOfWeek()));
        audit.setPreviousReason(previous == null ? null : previous.reason());
        audit.setNewReason(slot.getReason());
        audit.setChangedBy(manager);
        audit.setChangedAt(LocalDateTime.now(this.receptionClock));
        this.blockedActivityAuditRepository.save(audit);
    }

    private GroupSnapshot snapshot(DaycareGroupEntity group) {
        return new GroupSnapshot(
                group.getName(),
                group.getRoom(),
                group.getShift() == null ? null : group.getShift().name(),
                daysToString(group.getDaysOfWeek()),
                group.getMaxCapacity(),
                caregiverId(group),
                Boolean.TRUE.equals(group.getActive())
        );
    }

    private BlockedSnapshot snapshot(BlockedCommonActivityEntity slot) {
        return new BlockedSnapshot(
                slot.getStartTime(),
                slot.getEndTime(),
                daysToString(slot.getDaysOfWeek()),
                slot.getReason()
        );
    }

    private ManagerDaycareGroupDto toGroupDto(DaycareGroupEntity group) {
        UserEntity caregiver = group.getCaregiver();
        return new ManagerDaycareGroupDto(
                group.getId(),
                group.getName(),
                group.getRoom(),
                group.getShift() == null ? null : group.getShift().name(),
                sortedDays(group.getDaysOfWeek()),
                group.getMaxCapacity(),
                caregiverId(group),
                caregiver == null ? null : caregiver.getFirstName() + " " + caregiver.getLastName(),
                Boolean.TRUE.equals(group.getActive())
        );
    }

    private ManagerCaregiverOptionDto toCaregiverOption(UserEntity caregiver, List<DaycareGroupEntity> groups) {
        DaycareGroupEntity assignedGroup = groups.stream()
                .filter(group -> group.getCaregiver() != null
                        && group.getCaregiver().getId().equals(caregiver.getId()))
                .findFirst()
                .orElse(null);
        return new ManagerCaregiverOptionDto(
                caregiver.getId(),
                caregiver.getFirstName() + " " + caregiver.getLastName(),
                assignedGroup == null ? null : assignedGroup.getId(),
                assignedGroup == null ? null : assignedGroup.getName()
        );
    }

    private BlockedCommonActivityDto toBlockedActivityDto(BlockedCommonActivityEntity slot) {
        return new BlockedCommonActivityDto(
                slot.getId(),
                sortedDays(slot.getDaysOfWeek()),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getReason()
        );
    }

    private List<Integer> sortedDays(List<Integer> days) {
        return days.stream().sorted(Comparator.naturalOrder()).toList();
    }

    private String daysToString(List<Integer> days) {
        return sortedDays(days).stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private Long caregiverId(DaycareGroupEntity group) {
        return group.getCaregiver() == null ? null : group.getCaregiver().getId();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void validateIdentifier(Long id, String label) {
        if (id == null || id < 0) {
            throw new IllegalArgumentException("El identificador de " + label + " no es válido.");
        }
    }

    private record GroupValues(
            String name,
            String room,
            DaycareShift shift,
            List<Integer> daysOfWeek,
            int capacityMax
    ) {
    }

    private record BlockedValues(List<Integer> daysOfWeek, LocalTime startTime, LocalTime endTime, String reason) {
    }

    private record GroupSnapshot(
            String name,
            String room,
            String shift,
            String days,
            Integer capacityMax,
            Long caregiverId,
            boolean active
    ) {
    }

    private record BlockedSnapshot(LocalTime startTime, LocalTime endTime, String days, String reason) {
    }
}
