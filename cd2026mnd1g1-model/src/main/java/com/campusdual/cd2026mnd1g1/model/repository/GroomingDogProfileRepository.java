package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.GroomingDogProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GroomingDogProfileRepository extends JpaRepository<GroomingDogProfileEntity, Long> {

    Optional<GroomingDogProfileEntity> findByDog_Id(Long dogId);
}
