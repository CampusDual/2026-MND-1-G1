package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.BlockedCommonActivityAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BlockedCommonActivityAuditRepository
        extends JpaRepository<BlockedCommonActivityAuditEntity, Long> {
}
