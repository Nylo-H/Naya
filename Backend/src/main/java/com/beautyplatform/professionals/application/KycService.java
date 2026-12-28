package com.beautyplatform.professionals.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.KycDecision;
import com.beautyplatform.professionals.domain.KycDocument;
import com.beautyplatform.professionals.domain.KycDocumentRepository;
import com.beautyplatform.professionals.domain.KycDocumentType;
import com.beautyplatform.professionals.domain.KycSubmission;
import com.beautyplatform.professionals.domain.KycSubmissionRepository;
import com.beautyplatform.professionals.domain.KycSubmissionStatus;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.professionals.domain.VerificationStatus;
import com.beautyplatform.professionals.presentation.dto.KycDocumentRequest;
import com.beautyplatform.professionals.presentation.dto.KycReviewRequest;
import com.beautyplatform.professionals.presentation.dto.KycSubmissionRequest;
import com.beautyplatform.professionals.presentation.dto.KycSubmissionResponse;
import com.beautyplatform.users.domain.User;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class KycService {

    private final KycSubmissionRepository submissionRepository;
    private final KycDocumentRepository documentRepository;
    private final ProfessionalProfileRepository profileRepository;

    public KycService(KycSubmissionRepository submissionRepository,
                      KycDocumentRepository documentRepository,
                      ProfessionalProfileRepository profileRepository) {
        this.submissionRepository = submissionRepository;
        this.documentRepository = documentRepository;
        this.profileRepository = profileRepository;
    }

    public KycSubmissionResponse submit(User user, KycSubmissionRequest request) {
        ProfessionalProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", user.getId()));

        if (submissionRepository.existsByProfessionalProfileIdAndStatus(profile.getId(), KycSubmissionStatus.PENDING)) {
            throw new BusinessException("kyc.pending_submission_exists", ErrorCode.CONFLICT);
        }

        validateDocuments(request.documents());

        KycSubmission submission = new KycSubmission();
        submission.setProfessionalProfileId(profile.getId());
        submission = submissionRepository.save(submission);

        final Long submissionId = submission.getId();
        List<KycDocument> documents = request.documents().stream().map(doc -> {
            KycDocument kycDoc = new KycDocument();
            kycDoc.setKycSubmissionId(submissionId);
            kycDoc.setDocumentType(doc.documentType());
            kycDoc.setDocumentUrl(doc.documentUrl());
            kycDoc.setOriginalFileName(doc.originalFileName());
            return kycDoc;
        }).toList();
        documentRepository.saveAll(documents);

        profile.setVerificationStatus(VerificationStatus.PENDING);
        profileRepository.save(profile);

        List<KycDocument> savedDocs = documentRepository.findByKycSubmissionId(submissionId);
        return KycSubmissionResponse.from(submission, savedDocs);
    }

    public KycSubmissionResponse review(User admin, Long submissionId, KycReviewRequest request) {
        KycSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("KycSubmission", "id", submissionId));

        ProfessionalProfile profile = profileRepository.findById(submission.getProfessionalProfileId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", submission.getProfessionalProfileId()));

        KycSubmissionStatus status = request.decision() == KycDecision.APPROVED
                ? KycSubmissionStatus.APPROVED : KycSubmissionStatus.REJECTED;
        submission.setStatus(status);
        submission.setReviewNote(request.reviewNote());
        submission.setReviewedBy(admin.getId());
        submission.setReviewedAt(Instant.now());
        submissionRepository.save(submission);

        if (request.decision() == KycDecision.APPROVED) {
            profile.setVerificationStatus(VerificationStatus.VERIFIED);
        } else {
            profile.setVerificationStatus(VerificationStatus.REJECTED);
        }
        profileRepository.save(profile);

        List<KycDocument> docs = documentRepository.findByKycSubmissionId(submissionId);
        return KycSubmissionResponse.from(submission, docs);
    }

    @Transactional(readOnly = true)
    public KycSubmissionResponse getMySubmission(User user) {
        ProfessionalProfile profile = profileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", user.getId()));

        KycSubmission submission = submissionRepository
                .findTopByProfessionalProfileIdOrderByCreatedAtDesc(profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("KycSubmission", "profileId", profile.getId()));

        List<KycDocument> docs = documentRepository.findByKycSubmissionId(submission.getId());
        return KycSubmissionResponse.from(submission, docs);
    }

    @Transactional(readOnly = true)
    public Page<KycSubmissionResponse> listPending(Pageable pageable) {
        return submissionRepository.findByStatus(KycSubmissionStatus.PENDING, pageable)
                .map(s -> KycSubmissionResponse.from(s, documentRepository.findByKycSubmissionId(s.getId())));
    }

    private void validateDocuments(List<KycDocumentRequest> documents) {
        Set<KycDocumentType> required = EnumSet.allOf(KycDocumentType.class);
        Set<KycDocumentType> provided = documents.stream()
                .map(KycDocumentRequest::documentType)
                .collect(Collectors.toSet());

        if (provided.size() < documents.size()) {
            // Duplicate document types provided
            throw new BusinessException("kyc.duplicate_document_type", ErrorCode.BAD_REQUEST);
        }
        if (!provided.containsAll(required)) {
            // Missing required document types
            throw new BusinessException("kyc.missing_document_type", ErrorCode.BAD_REQUEST);
        }
    }
}
