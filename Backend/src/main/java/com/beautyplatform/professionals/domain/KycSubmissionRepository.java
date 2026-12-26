package com.beautyplatform.professionals.domain;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KycSubmissionRepository extends JpaRepository<KycSubmission, Long> {

    Optional<KycSubmission> findTopByProfessionalProfileIdOrderByCreatedAtDesc(Long profileId);

    Page<KycSubmission> findByStatus(KycSubmissionStatus status, Pageable pageable);

    boolean existsByProfessionalProfileIdAndStatus(Long profileId, KycSubmissionStatus status);
}
