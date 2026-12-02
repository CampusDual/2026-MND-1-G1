package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.GroupCapacityChangeEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupCapacityChangeRepository extends JpaRepository<GroupCapacityChangeEntity, Long> {

    @EntityGraph(attributePaths = {"group", "changedBy"})
    List<GroupCapacityChangeEntity> findByGroup_Center_IdOrderByChangedAtDescIdDesc(Long centerId);
}
