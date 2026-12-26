package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.KycDocument;
import com.beautyplatform.professionals.domain.KycSubmission;
import java.time.Instant;
import java.util.List;

public record KycSubmissionResponse(
        Long id,
        Long professionalProfileId,
        String status,
        String reviewNote,
        Instant reviewedAt,
        List<KycDocumentDto> documents,
        Instant createdAt
) {
    public record KycDocumentDto(Long id, String documentType, String documentUrl, String originalFileName) {
        public static KycDocumentDto from(KycDocument doc) {
            return new KycDocumentDto(doc.getId(), doc.getDocumentType().name(), doc.getDocumentUrl(), doc.getOriginalFileName());
        }
    }

    public static KycSubmissionResponse from(KycSubmission submission, List<KycDocument> documents) {
        return new KycSubmissionResponse(
                submission.getId(),
                submission.getProfessionalProfileId(),
                submission.getStatus().name(),
                submission.getReviewNote(),
                submission.getReviewedAt(),
                documents.stream().map(KycDocumentDto::from).toList(),
                submission.getCreatedAt()
        );
    }
}
