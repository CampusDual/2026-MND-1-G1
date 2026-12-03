package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.BlockedCommonActivityEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BlockedCommonActivityRepository extends JpaRepository<BlockedCommonActivityEntity, Long> {

    List<BlockedCommonActivityEntity> findByCenter_IdAndActiveTrueOrderByStartTimeAscIdAsc(Long centerId);

    List<BlockedCommonActivityEntity> findByCenter_IdAndActiveTrueAndDaysOfWeekContainingOrderByStartTimeAsc(
            Long centerId,
            Integer dayOfWeek
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT slot FROM BlockedCommonActivityEntity slot
            WHERE slot.id = :slotId
              AND slot.center.id = :centerId
            """)
    Optional<BlockedCommonActivityEntity> findByIdAndCenterIdForUpdate(
            @Param("slotId") Long slotId,
            @Param("centerId") Long centerId
    );
}
