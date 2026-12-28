package com.beautyplatform.professionals.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KycDocumentRepository extends JpaRepository<KycDocument, Long> {

    List<KycDocument> findByKycSubmissionId(Long submissionId);
}
