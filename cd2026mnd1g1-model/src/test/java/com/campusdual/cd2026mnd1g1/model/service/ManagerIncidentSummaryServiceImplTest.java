package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerIncidentSummaryDto;
import com.campusdual.cd2026mnd1g1.model.entity.CenterEntity;
import com.campusdual.cd2026mnd1g1.model.entity.CenterType;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentSeverity;
import com.campusdual.cd2026mnd1g1.model.entity.RoleEntity;
import com.campusdual.cd2026mnd1g1.model.entity.UserEntity;
import com.campusdual.cd2026mnd1g1.model.repository.IncidentRepository;
import com.campusdual.cd2026mnd1g1.model.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManagerIncidentSummaryServiceImplTest {

    private static final Long CENTER_ID = 42L;
    private static final String USERNAME = "manager";
    private static final LocalDate MADRID_TODAY = LocalDate.of(2026, 12, 12);

    @Mock
    private UserRepository userRepository;

    @Mock
    private IncidentRepository incidentRepository;

    private ManagerIncidentSummaryServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-11T23:30:00Z"),
                ZoneId.of("UTC")
        );
        this.service = new ManagerIncidentSummaryServiceImpl(
                this.userRepository,
                this.incidentRepository,
                clock
        );

        CenterEntity center = mock(CenterEntity.class);
        RoleEntity role = mock(RoleEntity.class);
        UserEntity manager = mock(UserEntity.class);
        when(center.getId()).thenReturn(CENTER_ID);
        when(center.getActive()).thenReturn(true);
        when(center.getType()).thenReturn(CenterType.PROPIA);
        when(role.getName()).thenReturn("GERENTE");
        when(manager.getCenter()).thenReturn(center);
        when(manager.getRole()).thenReturn(role);
        when(manager.getActive()).thenReturn(true);
        when(this.userRepository.findByUsernameOrEmail(USERNAME, USERNAME)).thenReturn(Optional.of(manager));
    }

    @Test
    void returnsOneMildIncidentWhenThereAreNoOtherSeverities() {
        when(this.incidentRepository.findTodayCountsBySeverityForCenter(
                CENTER_ID, MADRID_TODAY.atStartOfDay(), MADRID_TODAY.plusDays(1).atStartOfDay()
        )).thenReturn(List.of(severityCount(IncidentSeverity.LEVE, 1L)));

        ManagerIncidentSummaryDto summary = this.service.findTodaySummary(USERNAME);

        assertEquals(new ManagerIncidentSummaryDto(1, 1, 0, 0), summary);
        verifyTodayQuery();
    }

    @Test
    void highlightsGraveIncidentsInTheSeverityCounts() {
        when(this.incidentRepository.findTodayCountsBySeverityForCenter(
                CENTER_ID, MADRID_TODAY.atStartOfDay(), MADRID_TODAY.plusDays(1).atStartOfDay()
        )).thenReturn(List.of(
                severityCount(IncidentSeverity.LEVE, 1L),
                severityCount(IncidentSeverity.MODERADA, 2L),
                severityCount(IncidentSeverity.GRAVE, 1L)
        ));

        ManagerIncidentSummaryDto summary = this.service.findTodaySummary(USERNAME);

        assertEquals(new ManagerIncidentSummaryDto(4, 1, 2, 1), summary);
        verifyTodayQuery();
    }

    @Test
    void returnsZeroWhenNoIncidentBelongsToTheManagersCenter() {
        when(this.incidentRepository.findTodayCountsBySeverityForCenter(
                CENTER_ID, MADRID_TODAY.atStartOfDay(), MADRID_TODAY.plusDays(1).atStartOfDay()
        )).thenReturn(List.of());

        ManagerIncidentSummaryDto summary = this.service.findTodaySummary(USERNAME);

        assertEquals(new ManagerIncidentSummaryDto(0, 0, 0, 0), summary);
        verifyTodayQuery();
    }

    private IncidentRepository.IncidentSeverityCount severityCount(IncidentSeverity severity, Long count) {
        return new SeverityCountProjection(severity, count);
    }

    private void verifyTodayQuery() {
        verify(this.incidentRepository).findTodayCountsBySeverityForCenter(
                CENTER_ID, MADRID_TODAY.atStartOfDay(), MADRID_TODAY.plusDays(1).atStartOfDay()
        );
    }

    private record SeverityCountProjection(
            IncidentSeverity severity,
            Long incidentCount
    ) implements IncidentRepository.IncidentSeverityCount {
        @Override
        public IncidentSeverity getSeverity() {
            return this.severity;
        }

        @Override
        public Long getIncidentCount() {
            return this.incidentCount;
        }
    }
}
