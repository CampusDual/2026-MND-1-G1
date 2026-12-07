package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.TutorDogDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogAllergyDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogAuthorizedPersonEditInputDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogEditResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogAllergyInputDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogAuthorizedPersonInputDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogCreateRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogCreateResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.IncidentNotificationPreferenceDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogMedicationInputDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogPageDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogSummaryDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorAuthorizedPersonDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDailySummaryDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDailySummaryDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorIncidentNoticeDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationTypeDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationCountDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorReservationDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileEditResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileUpdateRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.IncidentSeverityDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorMedicationDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogUpdateRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.TutorPortalService;
import com.campusdual.cd2026mnd1g1.model.entity.AllergyEntity;
import com.campusdual.cd2026mnd1g1.model.entity.AuthorizedPersonEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DailySummaryEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DailySummaryReadEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DogEntity;
import com.campusdual.cd2026mnd1g1.model.entity.DogSize;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentNotificationPreference;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentReadEntity;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentSeverity;
import com.campusdual.cd2026mnd1g1.model.entity.MedicationEntity;
import com.campusdual.cd2026mnd1g1.model.entity.TutorEntity;
import com.campusdual.cd2026mnd1g1.model.entity.TutorDogSubmissionEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.entity.ReservationEntity;
import com.campusdual.cd2026mnd1g1.model.entity.TutorProfileAuditEntity;
import com.campusdual.cd2026mnd1g1.model.exception.DuplicateTutorDogSubmissionException;
import com.campusdual.cd2026mnd1g1.model.exception.ResourceNotFoundException;
import com.campusdual.cd2026mnd1g1.model.exception.TutorAccountInconsistentException;
import com.campusdual.cd2026mnd1g1.model.exception.TutorAccountNotLinkedException;
import com.campusdual.cd2026mnd1g1.model.exception.TutorReservationAccessDeniedException;
import com.campusdual.cd2026mnd1g1.model.repository.AllergyRepository;
import com.campusdual.cd2026mnd1g1.model.repository.AuthorizedPersonRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DogRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DailySummaryReadRepository;
import com.campusdual.cd2026mnd1g1.model.repository.DailySummaryRepository;
import com.campusdual.cd2026mnd1g1.model.repository.IncidentReadRepository;
import com.campusdual.cd2026mnd1g1.model.repository.IncidentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.MedicationRepository;
import com.campusdual.cd2026mnd1g1.model.repository.TutorDogSubmissionRepository;
import com.campusdual.cd2026mnd1g1.model.repository.TutorRepository;
import com.campusdual.cd2026mnd1g1.model.repository.ReservationRepository;
import com.campusdual.cd2026mnd1g1.model.repository.TutorProfileAuditRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class TutorPortalServiceImpl implements TutorPortalService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TutorPortalServiceImpl.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final DogRepository dogRepository;
    private final AllergyRepository allergyRepository;
    private final MedicationRepository medicationRepository;
    private final AuthorizedPersonRepository authorizedPersonRepository;
    private final TutorRepository tutorRepository;
    private final TutorDogSubmissionRepository submissionRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final DailySummaryReadRepository dailySummaryReadRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentReadRepository incidentReadRepository;
    private final ReservationRepository reservationRepository;
    private final TutorProfileAuditRepository tutorProfileAuditRepository;
    private final Clock receptionClock;

    public TutorPortalServiceImpl(
            UserRepository userRepository,
            DogRepository dogRepository,
            AllergyRepository allergyRepository,
            MedicationRepository medicationRepository,
            AuthorizedPersonRepository authorizedPersonRepository,
            TutorRepository tutorRepository,
            TutorDogSubmissionRepository submissionRepository,
            DailySummaryRepository dailySummaryRepository,
            DailySummaryReadRepository dailySummaryReadRepository,
            IncidentRepository incidentRepository,
            IncidentReadRepository incidentReadRepository,
            ReservationRepository reservationRepository,
            TutorProfileAuditRepository tutorProfileAuditRepository,
            Clock receptionClock
    ) {
        this.userRepository = userRepository;
        this.dogRepository = dogRepository;
        this.allergyRepository = allergyRepository;
        this.medicationRepository = medicationRepository;
        this.authorizedPersonRepository = authorizedPersonRepository;
        this.tutorRepository = tutorRepository;
        this.submissionRepository = submissionRepository;
        this.dailySummaryRepository = dailySummaryRepository;
        this.dailySummaryReadRepository = dailySummaryReadRepository;
        this.incidentRepository = incidentRepository;
        this.incidentReadRepository = incidentReadRepository;
        this.reservationRepository = reservationRepository;
        this.tutorProfileAuditRepository = tutorProfileAuditRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    @Transactional(readOnly = true)
    public TutorProfileEditResultDto findMyProfile(String username) {
        UserEntity account = findLinkedAccount(username);
        TutorEntity tutor = account.getTutor();
        return new TutorProfileEditResultDto(mapProfile(tutor), tutorProfileTag(tutor));
    }

    @Override
    public TutorProfileEditResultDto updateMyProfile(
            TutorProfileUpdateRequestDto request,
            String ifMatch,
            String username
    ) {
        if (request == null) {
            throw new IllegalArgumentException("El cuerpo de la petición no puede ser nulo");
        }
        if (ifMatch == null || ifMatch.isBlank()) {
            throw new IllegalArgumentException("La ficha debe enviarse con su versión actual");
        }
        UserEntity account = findLinkedAccount(username);
        TutorEntity tutor = this.tutorRepository.findByIdForUpdate(account.getTutor().getId())
                .orElseThrow(() -> new ResourceNotFoundException("No existe la ficha vinculada"));

        String currentTag = tutorProfileTag(tutor);
        if (!ifMatch.trim().equals(currentTag)) {
            throw new IllegalStateException(
                    "El perfil ha cambiado desde que lo abriste. Recarga sus datos antes de guardar."
            );
        }

        String firstName = requiredProfileText(request.firstName(), "El nombre es obligatorio", 120);
        String lastName = requiredProfileText(request.lastName(), "Los apellidos son obligatorios", 160);
        String phone = requiredProfileText(request.phone(), "El teléfono es obligatorio", 30);

        if (!Objects.equals(tutor.getFirstName(), firstName)
                || !Objects.equals(tutor.getLastName(), lastName)
                || !Objects.equals(tutor.getPhone(), phone)) {
            String previousFirstName = tutor.getFirstName();
            String previousLastName = tutor.getLastName();
            String previousPhone = tutor.getPhone();

            tutor.setFirstName(firstName);
            tutor.setLastName(lastName);
            tutor.setPhone(phone);
            TutorEntity saved = this.tutorRepository.saveAndFlush(tutor);

            TutorProfileAuditEntity audit = new TutorProfileAuditEntity();
            audit.setTutor(saved);
            audit.setChangedBy(account);
            audit.setPreviousFirstName(previousFirstName);
            audit.setNewFirstName(saved.getFirstName());
            audit.setPreviousLastName(previousLastName);
            audit.setNewLastName(saved.getLastName());
            audit.setPreviousPhone(previousPhone);
            audit.setNewPhone(saved.getPhone());
            audit.setChangedAt(LocalDateTime.now(this.receptionClock));
            this.tutorProfileAuditRepository.save(audit);
            return new TutorProfileEditResultDto(mapProfile(saved), tutorProfileTag(saved));
        }
        return new TutorProfileEditResultDto(mapProfile(tutor), currentTag);
    }

    public static String tutorProfileTag(TutorEntity tutor) {
        StringBuilder value = new StringBuilder();
        appendTagValue(value, tutor.getId() == null ? "0" : String.valueOf(tutor.getId()));
        appendTagValue(value, tutor.getFirstName());
        appendTagValue(value, tutor.getLastName());
        appendTagValue(value, tutor.getNationalId());
        appendTagValue(value, tutor.getPhone());
        appendTagValue(value, tutor.getEmail());
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.toString().getBytes(StandardCharsets.UTF_8));
            return "\"" + HexFormat.of().formatHex(digest) + "\"";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No se pudo verificar la versión del perfil", exception);
        }
    }

    private TutorProfileDto mapProfile(TutorEntity tutor) {
        return new TutorProfileDto(
                tutor.getId(),
                tutor.getFirstName(),
                tutor.getLastName(),
                tutor.getNationalId(),
                tutor.getPhone(),
                tutor.getEmail(),
                tutor.getCenter() == null ? null : tutor.getCenter().getName()
        );
    }

    private String requiredProfileText(String value, String message, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(message.replace("obligatorio", "no válido")
                    + " (máximo " + maxLength + " caracteres)");
        }
        return normalized;
    }

    private static void appendTagValue(StringBuilder target, String value) {
        String safeValue = value == null ? "" : value;
        target.append(safeValue.length()).append(':').append(safeValue);
    }

    @Override
    public TutorDogPageDto findMyDogs(String username, int page, int size) {
        validatePaging(page, size);
        UserEntity account = findLinkedAccount(username);
        Page<DogEntity> dogs = this.dogRepository.findTutorPortalDogs(
                account.getTutor().getId(),
                account.getCenter().getId(),
                PageRequest.of(page, size, Sort.by(
                        Sort.Order.asc("name").ignoreCase(),
                        Sort.Order.asc("id")
                ))
        );
        return new TutorDogPageDto(
                dogs.getContent().stream()
                        .map(dog -> new TutorDogSummaryDto(
                                dog.getId(),
                                dog.getName(),
                                dog.getBreed(),
                                dog.getSize().name(),
                                dog.getPhotoUrl() != null && !dog.getPhotoUrl().isBlank()
                        ))
                        .toList(),
                dogs.getNumber(),
                dogs.getSize(),
                dogs.getTotalElements(),
                dogs.getTotalPages()
        );
    }

    @Override
    public TutorDogDetailDto findMyDog(Long dogId, String username) {
        return findMyDogVersioned(dogId, username).dog();
    }

    @Override
    public TutorDogEditResultDto findMyDogVersioned(Long dogId, String username) {
        DogEntity dog = findOwnedDog(dogId, username);
        return new TutorDogEditResultDto(mapDetail(dog), dogTag(dog), null, false);
    }

    @Override
    public String findMyDogPhotoReference(Long dogId, String username) {
        DogEntity dog = findOwnedDog(dogId, username);
        if (dog.getPhotoUrl() == null || dog.getPhotoUrl().isBlank()) {
            throw new ResourceNotFoundException("No hay una foto disponible para este perro");
        }
        return dog.getPhotoUrl();
    }

    @Override
    public List<TutorAuthorizedPersonDto> findMyAuthorizedPersons(String username) {
        UserEntity account = findLinkedAccount(username);
        return this.authorizedPersonRepository
                .findByTutor_IdAndRevokedAtIsNullOrderByNameAscIdAsc(account.getTutor().getId())
                .stream()
                .map(person -> new TutorAuthorizedPersonDto(person.getId(), person.getName(), person.getPhone()))
                .toList();
    }

    @Override
    public List<TutorDailySummaryDto> findMyDailySummaries(Long dogId, String username) {
        validateDailySummaryIds(dogId, null);
        DogEntity dog = findOwnedDog(dogId, username);
        List<DailySummaryEntity> summaries = this.dailySummaryRepository.findPublishedTutorSummaries(
                dogId,
                dog.getTutor().getId(),
                dog.getCenter().getId()
        );
        if (summaries.isEmpty()) {
            return List.of();
        }
        List<Long> summaryIds = summaries.stream().map(DailySummaryEntity::getId).toList();
        Set<Long> viewedSummaryIds = new HashSet<>(this.dailySummaryReadRepository
                .findByTutor_IdAndSummary_IdIn(dog.getTutor().getId(), summaryIds)
                .stream()
                .map(read -> read.getSummary().getId())
                .toList());
        return summaries.stream()
                .map(summary -> new TutorDailySummaryDto(
                        summary.getId(),
                        summary.getReservation().getDate(),
                        summary.getReservation().getDog().getName(),
                        summary.getStatus(),
                        viewedSummaryIds.contains(summary.getId())
                ))
                .toList();
    }

    @Override
    public List<TutorReservationDto> findMyReservations(String username) {
        UserEntity account = findInternalTutorAccount(username);
        return this.reservationRepository.findTutorPortalReservations(
                        account.getTutor().getId(),
                        account.getCenter().getId()
                )
                .stream()
                .map(this::toTutorReservation)
                .toList();
    }

    @Override
    public TutorReservationDto findMyReservation(Long reservationId, String username) {
        validateReservationId(reservationId);
        UserEntity account = findInternalTutorAccount(username);
        ReservationEntity reservation = this.reservationRepository.findTutorPortalReservation(
                        reservationId,
                        account.getTutor().getId(),
                        account.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("La reserva no está disponible"));
        return toTutorReservation(reservation);
    }

    private TutorReservationDto toTutorReservation(ReservationEntity reservation) {
        return new TutorReservationDto(
                reservation.getId(),
                reservation.getDate(),
                reservation.getDog().getName(),
                reservation.getStatus().name()
        );
    }

    private UserEntity findInternalTutorAccount(String username) {
        UserEntity account = findLinkedAccount(username);
        if (account.getCenter().getType() != CenterType.PROPIA) {
            throw new TutorReservationAccessDeniedException();
        }
        return account;
    }

    private void validateReservationId(Long reservationId) {
        if (reservationId == null || reservationId < 0) {
            throw new IllegalArgumentException("El identificador de reserva no es válido");
        }
    }

    @Override
    public TutorDailySummaryDetailDto findMyDailySummary(Long dogId, Long summaryId, String username) {
        validateDailySummaryIds(dogId, summaryId);
        DogEntity dog = findOwnedDog(dogId, username);
        DailySummaryEntity summary = this.dailySummaryRepository.findPublishedTutorSummary(
                        summaryId,
                        dogId,
                        dog.getTutor().getId(),
                        dog.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("El resumen diario no está disponible"));
        boolean viewed = this.dailySummaryReadRepository
                .findBySummary_IdAndTutor_Id(summaryId, dog.getTutor().getId())
                .isPresent();
        return new TutorDailySummaryDetailDto(
                summary.getId(),
                dog.getId(),
                summary.getReservation().getDate(),
                dog.getName(),
                summary.getStatus(),
                viewed,
                summary.getText(),
                summary.getPublishedAt()
        );
    }

    @Override
    @Transactional
    public void markMyDailySummaryAsViewed(Long dogId, Long summaryId, String username) {
        validateDailySummaryIds(dogId, summaryId);
        DogEntity dog = findOwnedDog(dogId, username);
        DailySummaryEntity summary = this.dailySummaryRepository.findPublishedTutorSummaryForUpdate(
                        summaryId,
                        dogId,
                        dog.getTutor().getId(),
                        dog.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("El resumen diario no está disponible"));
        if (this.dailySummaryReadRepository
                .findBySummary_IdAndTutor_Id(summaryId, dog.getTutor().getId())
                .isEmpty()) {
            DailySummaryReadEntity read = new DailySummaryReadEntity();
            read.setSummary(summary);
            read.setTutor(dog.getTutor());
            read.setViewedAt(LocalDateTime.now(this.receptionClock));
            this.dailySummaryReadRepository.save(read);
        }
    }

    @Override
    public TutorNotificationCountDto getMyNotificationCount(String username) {
        UserEntity account = findLinkedAccount(username);
        List<IncidentEntity> incidents = findNotifyableIncidents(account);
        long unreadIncidentCount = countUnreadIncidents(account, incidents);
        return new TutorNotificationCountDto(this.dailySummaryRepository.countUnreadTutorSummaries(
                account.getTutor().getId(),
                account.getCenter().getId()
        ) + unreadIncidentCount);
    }

    @Override
    public List<TutorNotificationDto> findMyNotifications(String username) {
        UserEntity account = findLinkedAccount(username);
        Long tutorId = account.getTutor().getId();
        List<DailySummaryEntity> summaries = this.dailySummaryRepository.findPublishedTutorNotifications(
                tutorId,
                account.getCenter().getId()
        );
        List<Long> summaryIds = summaries.stream().map(DailySummaryEntity::getId).toList();
        Set<Long> readSummaryIds = summaryIds.isEmpty()
                ? Set.of()
                : new HashSet<>(this.dailySummaryReadRepository
                        .findByTutor_IdAndSummary_IdIn(tutorId, summaryIds)
                        .stream()
                        .map(read -> read.getSummary().getId())
                        .toList());

        List<IncidentEntity> incidents = findNotifyableIncidents(account);
        List<Long> incidentIds = incidents.stream().map(IncidentEntity::getId).toList();
        Set<Long> readIncidentIds = incidentIds.isEmpty()
                ? Set.of()
                : new HashSet<>(this.incidentReadRepository
                        .findByTutor_IdAndIncident_IdIn(tutorId, incidentIds)
                        .stream()
                        .map(read -> read.getIncident().getId())
                        .toList());

        List<TutorNotificationDto> notifications = new ArrayList<>();
        summaries.forEach(summary -> notifications.add(new TutorNotificationDto(
                TutorNotificationTypeDto.RESUMEN_DIARIO,
                summary.getId(),
                summary.getReservation().getDog().getId(),
                summary.getReservation().getDog().getName(),
                summary.getPublishedAt() == null ? summary.getGeneratedAt() : summary.getPublishedAt(),
                readSummaryIds.contains(summary.getId()),
                null
        )));
        incidents.forEach(incident -> {
            DogEntity dog = findIncidentDog(incident);
            notifications.add(new TutorNotificationDto(
                    TutorNotificationTypeDto.AVISO_INCIDENCIA,
                    incident.getId(),
                    dog.getId(),
                    dog.getName(),
                    incident.getOccurredAt(),
                    readIncidentIds.contains(incident.getId()),
                    IncidentSeverityDto.valueOf(incident.getSeverity().name())
            ));
        });
        notifications.sort(Comparator.comparing(TutorNotificationDto::occurredAt).reversed()
                .thenComparing(TutorNotificationDto::type)
                .thenComparing(Comparator.comparingLong(TutorNotificationDto::itemId).reversed()));
        return List.copyOf(notifications);
    }

    @Override
    public TutorIncidentNoticeDetailDto findMyIncidentNotice(Long incidentId, String username) {
        validateIncidentId(incidentId);
        UserEntity account = findLinkedAccount(username);
        IncidentEntity incident = findNotifyableIncidents(account).stream()
                .filter(item -> item.getId().equals(incidentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("El aviso de incidencia no está disponible"));
        boolean read = this.incidentReadRepository
                .findByIncident_IdAndTutor_Id(incidentId, account.getTutor().getId())
                .isPresent();
        DogEntity dog = findIncidentDog(incident);
        return new TutorIncidentNoticeDetailDto(
                incident.getId(),
                dog.getId(),
                dog.getName(),
                incident.getOccurredAt(),
                IncidentSeverityDto.valueOf(incident.getSeverity().name()),
                incident.getDescription(),
                read
        );
    }

    @Override
    @Transactional
    public void markMyIncidentNoticeAsRead(Long incidentId, String username) {
        validateIncidentId(incidentId);
        IncidentEntity incident = this.incidentRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("El aviso de incidencia no está disponible"));
        UserEntity account = findLinkedAccount(username);
        boolean isVisible = findNotifyableIncidents(account).stream()
                .anyMatch(item -> item.getId().equals(incidentId));
        if (!isVisible) {
            throw new ResourceNotFoundException("El aviso de incidencia no está disponible");
        }
        if (this.incidentReadRepository
                .findByIncident_IdAndTutor_Id(incidentId, account.getTutor().getId())
                .isEmpty()) {
            IncidentReadEntity read = new IncidentReadEntity();
            read.setIncident(incident);
            read.setTutor(account.getTutor());
            read.setReadAt(LocalDateTime.now(this.receptionClock));
            this.incidentReadRepository.save(read);
        }
    }

    private long countUnreadIncidents(UserEntity account, List<IncidentEntity> incidents) {
        if (incidents.isEmpty()) {
            return 0;
        }
        List<Long> incidentIds = incidents.stream().map(IncidentEntity::getId).toList();
        return incidents.size() - this.incidentReadRepository
                .findByTutor_IdAndIncident_IdIn(account.getTutor().getId(), incidentIds)
                .size();
    }

    private List<IncidentEntity> findNotifyableIncidents(UserEntity account) {
        Long tutorId = account.getTutor().getId();
        Long centerId = account.getCenter().getId();
        List<IncidentEntity> incidents = new ArrayList<>(
                this.incidentRepository.findTutorReservationIncidents(tutorId, centerId)
        );
        incidents.addAll(this.incidentRepository.findTutorAppointmentIncidents(tutorId, centerId));
        return incidents.stream()
                .filter(incident -> incident.getSeverity() != null)
                .filter(incident -> incident.getNotificationPreference()
                        == IncidentNotificationPreference.NOTIFICACION)
                .sorted(Comparator.comparing(IncidentEntity::getOccurredAt).reversed()
                        .thenComparing(IncidentEntity::getId, Comparator.reverseOrder()))
                .toList();
    }

    private DogEntity findIncidentDog(IncidentEntity incident) {
        if (incident.getReservation() != null && incident.getReservation().getDog() != null) {
            return incident.getReservation().getDog();
        }
        if (incident.getAppointment() != null && incident.getAppointment().getDog() != null) {
            return incident.getAppointment().getDog();
        }
        throw new TutorAccountInconsistentException();
    }

    private void validateIncidentId(Long incidentId) {
        if (incidentId == null || incidentId < 0) {
            throw new IllegalArgumentException("El identificador de incidencia no es válido");
        }
    }

    private void validateDailySummaryIds(Long dogId, Long summaryId) {
        if (dogId == null || dogId < 0 || (summaryId != null && summaryId < 0)) {
            throw new IllegalArgumentException("Los identificadores del resumen y del perro no son válidos");
        }
    }

    @Override
    @Transactional
    public TutorDogCreateResultDto createMyDog(
            TutorDogCreateRequestDto request,
            String username,
            String idempotencyKey,
            String payloadHash,
            String photoReference
    ) {
        if (request == null) {
            throw new IllegalArgumentException("El cuerpo de la petición no puede ser nulo");
        }
        UserEntity account = findLinkedAccount(username);
        TutorEntity tutor = this.tutorRepository.findByIdForUpdate(account.getTutor().getId())
                .orElseThrow(TutorAccountInconsistentException::new);
        if (!account.getCenter().getId().equals(tutor.getCenter().getId())) {
            throw new TutorAccountInconsistentException();
        }

        TutorDogSubmissionEntity previous = this.submissionRepository
                .findByTutor_IdAndIdempotencyKey(tutor.getId(), idempotencyKey)
                .orElse(null);
        if (previous != null) {
            if (!previous.getPayloadHash().equals(payloadHash)) {
                throw new DuplicateTutorDogSubmissionException(
                        "La clave de reintento ya se utilizó con otros datos. Inicia una nueva alta."
                );
            }
            return new TutorDogCreateResultDto(mapDetail(previous.getDog()), true);
        }

        LocalDate today = LocalDate.now(this.receptionClock);
        if (request.birthDate() != null && request.birthDate().isAfter(today)) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura");
        }
        String name = requiredText(request.name(), "El nombre del perro es obligatorio");
        String breed = optionalText(request.breed());
        DogSize size = parseSize(request.size());

        DogEntity dog = new DogEntity();
        dog.setCenter(account.getCenter());
        dog.setTutor(tutor);
        dog.setName(name);
        dog.setBreed(breed);
        dog.setSize(size);
        dog.setBirthDate(request.birthDate());
        dog.setMildIncidentPreference(toPreference(request.mildIncidentPreference()));
        dog.setModerateIncidentPreference(toPreference(request.moderateIncidentPreference()));
        dog.setSevereIncidentPreference(toPreference(request.severeIncidentPreference()));
        dog.setFeedingInstructions(null);
        dog.setFeedingDeclaredByTutor(false);
        dog.setTemperament(null);
        dog.setTemperamentDeclaredByTutor(false);
        dog.setPhotoUrl(photoReference);
        dog.setActive(true);
        dog.setInformationDeclaredByTutor(true);
        dog.setCreatedAt(LocalDateTime.now(this.receptionClock));
        DogEntity savedDog = this.dogRepository.saveAndFlush(dog);

        for (TutorDogAllergyInputDto input : safeList(request.allergies())) {
            AllergyEntity allergy = new AllergyEntity();
            allergy.setDog(savedDog);
            allergy.setDescription(requiredText(
                    input == null ? null : input.description(),
                    "La descripción de cada alergia es obligatoria"
            ));
            allergy.setDeclaredByTutor(true);
            this.allergyRepository.save(allergy);
        }
        for (TutorDogMedicationInputDto input : safeList(request.medications())) {
            MedicationEntity medication = new MedicationEntity();
            medication.setDog(savedDog);
            medication.setMedication(requiredText(
                    input == null ? null : input.medication(),
                    "El nombre del medicamento es obligatorio"
            ));
            medication.setDosage(optionalText(input == null ? null : input.dosage()));
            medication.setInstructions(requiredText(
                    input == null ? null : input.instructions(),
                    "La pauta del medicamento es obligatoria"
            ));
            medication.setDeclaredByTutor(true);
            this.medicationRepository.save(medication);
        }
        for (TutorDogAuthorizedPersonInputDto input : safeList(request.authorizedPersons())) {
            String personName = optionalText(input == null ? null : input.name());
            String phone = optionalText(input == null ? null : input.phone());
            if (personName == null && phone == null) {
                continue;
            }
            if (personName == null || phone == null) {
                throw new IllegalArgumentException(
                        "Cada persona autorizada debe incluir nombre y teléfono, o dejarse completamente vacía"
                );
            }
            AuthorizedPersonEntity person = new AuthorizedPersonEntity();
            person.setTutor(tutor);
            person.setName(personName);
            person.setPhone(phone);
            person.setCreatedBy(account);
            person.setCreatedAt(LocalDateTime.now(this.receptionClock));
            this.authorizedPersonRepository.save(person);
        }

        TutorDogSubmissionEntity submission = new TutorDogSubmissionEntity();
        submission.setTutor(tutor);
        submission.setIdempotencyKey(idempotencyKey);
        submission.setPayloadHash(payloadHash);
        submission.setDog(savedDog);
        submission.setCreatedAt(LocalDateTime.now(this.receptionClock));
        this.submissionRepository.save(submission);
        return new TutorDogCreateResultDto(mapDetail(savedDog), false);
    }

    @Override
    @Transactional
    public TutorDogEditResultDto updateMyDog(
            Long dogId,
            TutorDogUpdateRequestDto request,
            String username,
            String ifMatch,
            String replacementPhotoReference
    ) {
        if (request == null) {
            throw new IllegalArgumentException("El cuerpo de la petición no puede ser nulo");
        }
        UserEntity account = findLinkedAccount(username);
        TutorEntity tutor = this.tutorRepository.findByIdForUpdate(account.getTutor().getId())
                .orElseThrow(TutorAccountInconsistentException::new);
        if (!account.getCenter().getId().equals(tutor.getCenter().getId())) {
            throw new TutorAccountInconsistentException();
        }
        DogEntity dog = this.dogRepository.findTutorPortalDogForUpdate(
                        dogId,
                        tutor.getId(),
                        account.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("Perro no encontrado"));
        String currentTag = dogTag(dog);
        if (ifMatch == null || !ifMatch.trim().equals(currentTag)) {
            throw new IllegalStateException(
                    "La ficha del perro ha cambiado desde que la abriste. Recarga sus datos antes de guardar."
            );
        }
        if (request.removePhoto() && replacementPhotoReference != null) {
            throw new IllegalArgumentException("No se puede reemplazar y retirar la foto en la misma operación");
        }
        LocalDate today = LocalDate.now(this.receptionClock);
        if (request.birthDate() != null && request.birthDate().isAfter(today)) {
            throw new IllegalArgumentException("La fecha de nacimiento no puede ser futura");
        }

        String name = requiredText(request.name(), "El nombre del perro es obligatorio");
        String breed = optionalText(request.breed());
        DogSize size = parseSize(request.size());
        validateLengths(breed);

        List<TutorDogAllergyInputDto> allergies = safeList(request.allergies());
        List<TutorDogMedicationInputDto> medications = safeList(request.medications());
        List<TutorDogAuthorizedPersonEditInputDto> authorizedPersons = safeList(request.authorizedPersons());
        validateCareInputs(allergies, medications);
        validateAuthorizedPersonInputs(authorizedPersons);
        List<AuthorizedPersonEntity> currentAuthorizedPersons = this.authorizedPersonRepository
                .findByTutor_IdAndRevokedAtIsNullOrderByNameAscIdAsc(tutor.getId());
        String previousPhotoReference = dog.getPhotoUrl();

        dog.setName(name);
        dog.setBreed(breed);
        dog.setSize(size);
        dog.setBirthDate(request.birthDate());
        dog.setMildIncidentPreference(toPreference(request.mildIncidentPreference()));
        dog.setModerateIncidentPreference(toPreference(request.moderateIncidentPreference()));
        dog.setSevereIncidentPreference(toPreference(request.severeIncidentPreference()));
        if (request.removePhoto()) {
            dog.setPhotoUrl(null);
        } else if (replacementPhotoReference != null) {
            dog.setPhotoUrl(replacementPhotoReference);
        }
        dog.setUpdatedBy(account);
        dog.setUpdatedAt(LocalDateTime.now(this.receptionClock));
        DogEntity savedDog = this.dogRepository.saveAndFlush(dog);

        this.allergyRepository.deleteAll(this.allergyRepository.findByDog_IdOrderByIdAsc(savedDog.getId())
                .stream()
                .filter(allergy -> Boolean.TRUE.equals(allergy.getDeclaredByTutor()))
                .toList());
        for (TutorDogAllergyInputDto input : allergies) {
            AllergyEntity allergy = new AllergyEntity();
            allergy.setDog(savedDog);
            allergy.setDescription(requiredText(input.description(), "La descripción de cada alergia es obligatoria"));
            allergy.setDeclaredByTutor(true);
            this.allergyRepository.save(allergy);
        }
        this.medicationRepository.deleteAll(this.medicationRepository.findByDog_Id(savedDog.getId())
                .stream()
                .filter(medication -> Boolean.TRUE.equals(medication.getDeclaredByTutor()))
                .toList());
        for (TutorDogMedicationInputDto input : medications) {
            MedicationEntity medication = new MedicationEntity();
            medication.setDog(savedDog);
            medication.setMedication(requiredText(input.medication(), "El nombre del medicamento es obligatorio"));
            medication.setDosage(optionalText(input.dosage()));
            medication.setInstructions(requiredText(input.instructions(), "La pauta del medicamento es obligatoria"));
            medication.setDeclaredByTutor(true);
            this.medicationRepository.save(medication);
        }
        updateAuthorizedPersons(authorizedPersons, currentAuthorizedPersons, tutor, account);
        this.allergyRepository.flush();
        this.medicationRepository.flush();
        this.authorizedPersonRepository.flush();

        boolean photoChanged = !Objects.equals(previousPhotoReference, savedDog.getPhotoUrl());
        return new TutorDogEditResultDto(
                mapDetail(savedDog),
                dogTag(savedDog),
                photoChanged ? previousPhotoReference : null,
                photoChanged
        );
    }

    private UserEntity findLinkedAccount(String username) {
        UserEntity account = this.userRepository.findPortalAccountByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No se ha encontrado la cuenta autenticada"));
        if (account.getTutor() == null) {
            throw new TutorAccountNotLinkedException();
        }
        if (account.getCenter() == null
                || account.getTutor().getCenter() == null
                || !account.getCenter().getId().equals(account.getTutor().getCenter().getId())) {
            LOGGER.error("Incoherencia de tutor/centro en la cuenta autenticada con id {}", account.getId());
            throw new TutorAccountInconsistentException();
        }
        return account;
    }

    private DogEntity findOwnedDog(Long dogId, String username) {
        if (dogId == null || dogId < 0) {
            throw new IllegalArgumentException("El identificador del perro no puede ser negativo");
        }
        UserEntity account = findLinkedAccount(username);
        return this.dogRepository.findTutorPortalDog(
                        dogId,
                        account.getTutor().getId(),
                        account.getCenter().getId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("Perro no encontrado"));
    }

    private TutorDogDetailDto mapDetail(DogEntity dog) {
        List<TutorDogAllergyDto> allergies = this.allergyRepository.findByDog_IdOrderByIdAsc(dog.getId())
                .stream()
                .map(allergy -> new TutorDogAllergyDto(
                        allergy.getDescription(),
                        Boolean.TRUE.equals(allergy.getDeclaredByTutor())
                ))
                .toList();
        List<TutorMedicationDto> medications = this.medicationRepository
                .findByDog_IdOrderByIdAsc(dog.getId())
                .stream()
                .map(medication -> new TutorMedicationDto(
                        medication.getMedication(),
                        medication.getDosage(),
                        medication.getInstructions(),
                        Boolean.TRUE.equals(medication.getDeclaredByTutor())
                ))
                .toList();
        return new TutorDogDetailDto(
                dog.getId(),
                dog.getName(),
                dog.getBreed(),
                dog.getSize().name(),
                dog.getBirthDate(),
                IncidentNotificationPreferenceDto.valueOf(dog.getMildIncidentPreference().name()),
                IncidentNotificationPreferenceDto.valueOf(dog.getModerateIncidentPreference().name()),
                IncidentNotificationPreferenceDto.valueOf(dog.getSevereIncidentPreference().name()),
                dog.getPhotoUrl() != null && !dog.getPhotoUrl().isBlank(),
                dog.getFeedingInstructions(),
                Boolean.TRUE.equals(dog.getFeedingDeclaredByTutor()),
                allergies,
                medications,
                this.authorizedPersonRepository
                        .findByTutor_IdAndRevokedAtIsNullOrderByNameAscIdAsc(dog.getTutor().getId())
                        .stream()
                        .map(this::mapAuthorizedPerson)
                        .toList()
        );
    }

    private TutorAuthorizedPersonDto mapAuthorizedPerson(AuthorizedPersonEntity person) {
        return new TutorAuthorizedPersonDto(person.getId(), person.getName(), person.getPhone());
    }

    private IncidentNotificationPreference toPreference(IncidentNotificationPreferenceDto preference) {
        if (preference == null) {
            throw new IllegalArgumentException("Las tres preferencias del protocolo son obligatorias");
        }
        return IncidentNotificationPreference.valueOf(preference.name());
    }

    private String dogTag(DogEntity dog) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            updateDigest(digest, dog.getId());
            updateDigest(digest, dog.getName());
            updateDigest(digest, dog.getBreed());
            updateDigest(digest, dog.getSize().name());
            updateDigest(digest, dog.getBirthDate() == null ? null : dog.getBirthDate().toString());
            updateDigest(digest, dog.getMildIncidentPreference().name());
            updateDigest(digest, dog.getModerateIncidentPreference().name());
            updateDigest(digest, dog.getSevereIncidentPreference().name());
            updateDigest(digest, dog.getFeedingInstructions());
            updateDigest(digest, dog.getPhotoUrl());
            updateDigest(digest, Boolean.TRUE.equals(dog.getFeedingDeclaredByTutor()) ? 1 : 0);
            for (AllergyEntity allergy : this.allergyRepository.findByDog_IdOrderByIdAsc(dog.getId())) {
                updateDigest(digest, allergy.getDescription());
                updateDigest(digest, Boolean.TRUE.equals(allergy.getDeclaredByTutor()) ? 1 : 0);
            }
            for (MedicationEntity medication : this.medicationRepository.findByDog_IdOrderByIdAsc(dog.getId())) {
                updateDigest(digest, medication.getMedication());
                updateDigest(digest, medication.getDosage());
                updateDigest(digest, medication.getInstructions());
                updateDigest(digest, Boolean.TRUE.equals(medication.getDeclaredByTutor()) ? 1 : 0);
            }
            if (dog.getTutor() != null) {
                for (AuthorizedPersonEntity person : this.authorizedPersonRepository
                        .findByTutor_IdAndRevokedAtIsNullOrderByNameAscIdAsc(dog.getTutor().getId())) {
                    updateDigest(digest, person.getId());
                    updateDigest(digest, person.getName());
                    updateDigest(digest, person.getPhone());
                }
            }
            return "\"" + HexFormat.of().formatHex(digest.digest()) + "\"";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No se pudo verificar la versión de la ficha", exception);
        }
    }

    private void updateDigest(MessageDigest digest, Long value) {
        updateDigest(digest, value == null ? null : value.toString());
    }

    private void updateDigest(MessageDigest digest, String value) {
        if (value == null) {
            digest.update(new byte[] {-1, -1, -1, -1});
            return;
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        int length = bytes.length;
        digest.update(new byte[] {
                (byte) (length >>> 24),
                (byte) (length >>> 16),
                (byte) (length >>> 8),
                (byte) length
        });
        digest.update(bytes);
    }

    private void updateDigest(MessageDigest digest, int value) {
        digest.update(new byte[] {
                (byte) (value >>> 24),
                (byte) (value >>> 16),
                (byte) (value >>> 8),
                (byte) value
        });
    }

    private void validateCareInputs(
            List<TutorDogAllergyInputDto> allergies,
            List<TutorDogMedicationInputDto> medications
    ) {
        for (TutorDogAllergyInputDto allergy : allergies) {
            requiredText(allergy == null ? null : allergy.description(),
                    "La descripción de cada alergia es obligatoria");
        }
        for (TutorDogMedicationInputDto medication : medications) {
            requiredText(medication == null ? null : medication.medication(),
                    "El nombre del medicamento es obligatorio");
            requiredText(medication == null ? null : medication.instructions(),
                    "La pauta del medicamento es obligatoria");
        }
    }

    private void validateAuthorizedPersonInputs(List<TutorDogAuthorizedPersonEditInputDto> inputs) {
        Set<Long> submittedIds = new HashSet<>();
        for (TutorDogAuthorizedPersonEditInputDto input : inputs) {
            if (input == null) {
                throw new IllegalArgumentException("La lista de personas autorizadas contiene una fila no válida");
            }
            requiredText(input.name(), "El nombre completo es obligatorio");
            requiredText(input.phone(), "El teléfono es obligatorio");
            if (input.id() != null && !submittedIds.add(input.id())) {
                throw new IllegalArgumentException("Una persona autorizada no puede aparecer más de una vez");
            }
        }
    }

    private void updateAuthorizedPersons(
            List<TutorDogAuthorizedPersonEditInputDto> inputs,
            List<AuthorizedPersonEntity> currentPersons,
            TutorEntity tutor,
            UserEntity account
    ) {
        Map<Long, AuthorizedPersonEntity> currentById = new HashMap<>();
        for (AuthorizedPersonEntity person : currentPersons) {
            currentById.put(person.getId(), person);
        }
        Set<Long> retainedIds = new HashSet<>();
        LocalDateTime now = LocalDateTime.now(this.receptionClock);
        for (TutorDogAuthorizedPersonEditInputDto input : inputs) {
            String name = requiredText(input.name(), "El nombre completo es obligatorio");
            String phone = requiredText(input.phone(), "El teléfono es obligatorio");
            if (input.id() == null) {
                AuthorizedPersonEntity person = new AuthorizedPersonEntity();
                person.setTutor(tutor);
                person.setName(name);
                person.setPhone(phone);
                person.setCreatedBy(account);
                person.setCreatedAt(now);
                this.authorizedPersonRepository.save(person);
                continue;
            }
            AuthorizedPersonEntity person = currentById.get(input.id());
            if (person == null) {
                throw new ResourceNotFoundException("No existe una autorización propia indicada en la solicitud");
            }
            retainedIds.add(person.getId());
            if (!person.getName().equals(name) || !person.getPhone().equals(phone)) {
                person.setName(name);
                person.setPhone(phone);
                person.setUpdatedBy(account);
                person.setUpdatedAt(now);
                this.authorizedPersonRepository.save(person);
            }
        }
        for (AuthorizedPersonEntity person : currentPersons) {
            if (!retainedIds.contains(person.getId())) {
                person.setRevokedBy(account);
                person.setRevokedAt(now);
                person.setUpdatedBy(account);
                person.setUpdatedAt(now);
                this.authorizedPersonRepository.save(person);
            }
        }
    }

    private void validateLengths(String breed) {
        if (breed != null && breed.length() > 120) {
            throw new IllegalArgumentException("La raza no puede superar 120 caracteres");
        }
    }

    private String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private DogSize parseSize(String size) {
        try {
            return DogSize.valueOf(requiredText(size, "El tamaño es obligatorio").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("El tamaño no es válido", exception);
        }
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private void validatePaging(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("La página debe ser positiva y el tamaño estar entre 1 y 100");
        }
    }
}
