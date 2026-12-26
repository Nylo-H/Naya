package com.beautyplatform.professionals.domain;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfessionalProfileRepository extends JpaRepository<ProfessionalProfile, Long> {

    Optional<ProfessionalProfile> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    Page<ProfessionalProfile> findByCity(String city, Pageable pageable);
}
