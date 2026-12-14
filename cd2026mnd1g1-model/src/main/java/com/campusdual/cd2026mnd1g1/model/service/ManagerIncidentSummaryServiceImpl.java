package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerIncidentSummaryDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerIncidentSummaryService;
import com.campusdual.cd2026mnd1g1.model.entity.CenterEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentSeverity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.exception.ManagerAccountNotConfiguredException;
import com.campusdual.cd2026mnd1g1.model.exception.OperationalUserNotFoundException;
import com.campusdual.cd2026mnd1g1.model.repository.IncidentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;

/**
 * Calcula el resumen diario de incidencias del centro propio de gerencia.
 */
@Service
public class ManagerIncidentSummaryServiceImpl implements ManagerIncidentSummaryService {

    private static final String MANAGER_ROLE = "GERENTE";
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Europe/Madrid");

    private final UserRepository userRepository;
    private final IncidentRepository incidentRepository;
    private final Clock receptionClock;

    public ManagerIncidentSummaryServiceImpl(
            UserRepository userRepository,
            IncidentRepository incidentRepository,
            Clock receptionClock
    ) {
        this.userRepository = userRepository;
        this.incidentRepository = incidentRepository;
        this.receptionClock = receptionClock;
    }

    @Override
    @Transactional(readOnly = true)
    public ManagerIncidentSummaryDto findTodaySummary(String username) {
        UserEntity manager = findActiveManager(username);
        LocalDate today = LocalDate.now(this.receptionClock.withZone(BUSINESS_ZONE));
        Map<IncidentSeverity, Long> counts = new EnumMap<>(IncidentSeverity.class);
        this.incidentRepository.findTodayCountsBySeverityForCenter(
                        manager.getCenter().getId(),
                        today.atStartOfDay(),
                        today.plusDays(1).atStartOfDay()
                )
                .forEach(count -> counts.put(count.getSeverity(), count.getIncidentCount()));

        long leves = counts.getOrDefault(IncidentSeverity.LEVE, 0L);
        long moderadas = counts.getOrDefault(IncidentSeverity.MODERADA, 0L);
        long graves = counts.getOrDefault(IncidentSeverity.GRAVE, 0L);
        return new ManagerIncidentSummaryDto(leves + moderadas + graves, leves, moderadas, graves);
    }

    private UserEntity findActiveManager(String username) {
        if (username == null || username.isBlank()) {
            throw new OperationalUserNotFoundException("No se pudo identificar al usuario autenticado.");
        }
        UserEntity manager = this.userRepository.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new OperationalUserNotFoundException(
                        "El usuario autenticado no tiene un centro asociado."
                ));
        if (!Boolean.TRUE.equals(manager.getActive())
                || manager.getRole() == null
                || !MANAGER_ROLE.equals(manager.getRole().getName())) {
            throw new OperationalUserNotFoundException(
                    "La cuenta gerente no está activa o no tiene el rol requerido."
            );
        }
        CenterEntity center = manager.getCenter();
        if (center == null || !Boolean.TRUE.equals(center.getActive()) || center.getType() != CenterType.PROPIA) {
            throw new ManagerAccountNotConfiguredException(
                    "La cuenta gerente no está vinculada a un centro propio activo."
            );
        }
        return manager;
    }
}
