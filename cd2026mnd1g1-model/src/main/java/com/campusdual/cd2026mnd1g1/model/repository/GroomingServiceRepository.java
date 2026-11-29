package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroomingServiceRepository extends JpaRepository<GroomingServiceEntity, Long> {

    List<GroomingServiceEntity> findByCenter_IdAndActiveTrueOrderByNameAscIdAsc(Long centerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<GroomingServiceEntity> findByIdAndCenter_IdAndActiveTrue(Long id, Long centerId);

    @Query("""
            SELECT service FROM GroomingServiceEntity service
            JOIN service.center center
            WHERE service.active = TRUE
              AND center.active = TRUE
              AND center.type = com.campusdual.cd2026mnd1g1.model.entity.CenterType.PROPIA
            ORDER BY LOWER(service.name), service.id
            """)
    List<GroomingServiceEntity> findAvailableCustomerServices();

    @Query("""
            SELECT service FROM GroomingServiceEntity service
            JOIN service.center center
            WHERE service.id = :serviceId
              AND service.active = TRUE
              AND center.active = TRUE
              AND center.type = com.campusdual.cd2026mnd1g1.model.entity.CenterType.PROPIA
            """)
    Optional<GroomingServiceEntity> findAvailableCustomerService(
            @Param("serviceId") Long serviceId
    );
}
