package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.IncidentReadEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a las marcas de lectura de incidencias por tutor.
 */
public interface IncidentReadRepository extends JpaRepository<IncidentReadEntity, Long> {

    Optional<IncidentReadEntity> findByIncident_IdAndTutor_Id(Long incidentId, Long tutorId);

    List<IncidentReadEntity> findByTutor_IdAndIncident_IdIn(Long tutorId, List<Long> incidentIds);
}
