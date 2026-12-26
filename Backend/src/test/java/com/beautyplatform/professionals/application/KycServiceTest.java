package com.beautyplatform.professionals.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.beautyplatform.common.exception.BusinessException;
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
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KycServiceTest {

    @Mock private KycSubmissionRepository submissionRepository;
    @Mock private KycDocumentRepository documentRepository;
    @Mock private ProfessionalProfileRepository profileRepository;

    private KycService kycService;

    @BeforeEach
    void setUp() {
        kycService = new KycService(submissionRepository, documentRepository, profileRepository);
    }

    private User createUser(long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail("user@example.com");
        user.setRole(role);
        return user;
    }

    private ProfessionalProfile createProfile(long profileId, long userId) {
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(profileId);
        profile.setUserId(userId);
        profile.setVerificationStatus(VerificationStatus.UNVERIFIED);
        return profile;
    }

    private KycSubmissionRequest validRequest() {
        return new KycSubmissionRequest(List.of(
                new KycDocumentRequest(KycDocumentType.NATIONAL_ID, "http://cdn/id.jpg", "id.jpg"),
                new KycDocumentRequest(KycDocumentType.PROFESSIONAL_CERTIFICATE, "http://cdn/cert.jpg", "cert.jpg"),
                new KycDocumentRequest(KycDocumentType.SELFIE_PHOTO, "http://cdn/selfie.jpg", "selfie.jpg")
        ));
    }

    @Test
    void submit_createsSubmission_withThreeDocuments() {
        User user = createUser(1L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(10L, 1L);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(submissionRepository.existsByProfessionalProfileIdAndStatus(10L, KycSubmissionStatus.PENDING)).thenReturn(false);
        when(submissionRepository.save(any())).thenAnswer(inv -> { KycSubmission s = inv.getArgument(0); s.setId(1L); return s; });
        when(documentRepository.saveAll(any())).thenReturn(Collections.emptyList());
        when(documentRepository.findByKycSubmissionId(1L)).thenReturn(Collections.emptyList());
        when(profileRepository.save(profile)).thenReturn(profile);

        KycSubmissionResponse response = kycService.submit(user, validRequest());

        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(profile.getVerificationStatus()).isEqualTo(VerificationStatus.PENDING);
        verify(profileRepository).save(profile);
    }

    @Test
    void submit_throwsBadRequest_whenMissingDocumentType() {
        User user = createUser(1L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(10L, 1L);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(submissionRepository.existsByProfessionalProfileIdAndStatus(10L, KycSubmissionStatus.PENDING)).thenReturn(false);

        KycSubmissionRequest request = new KycSubmissionRequest(List.of(
                new KycDocumentRequest(KycDocumentType.NATIONAL_ID, "http://cdn/id.jpg", "id.jpg"),
                new KycDocumentRequest(KycDocumentType.NATIONAL_ID, "http://cdn/id2.jpg", "id2.jpg"),
                new KycDocumentRequest(KycDocumentType.SELFIE_PHOTO, "http://cdn/selfie.jpg", "selfie.jpg")
        ));

        assertThatThrownBy(() -> kycService.submit(user, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).contains("kyc.duplicate_document_type"));
    }

    @Test
    void submit_throwsConflict_whenPendingSubmissionExists() {
        User user = createUser(1L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(10L, 1L);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(submissionRepository.existsByProfessionalProfileIdAndStatus(10L, KycSubmissionStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> kycService.submit(user, validRequest()))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).contains("kyc.pending_submission_exists"));
    }

    @Test
    void review_approve_setsProfileToVerified() {
        User admin = createUser(99L, Role.ADMIN);
        KycSubmission submission = new KycSubmission();
        submission.setId(1L);
        submission.setProfessionalProfileId(10L);
        submission.setStatus(KycSubmissionStatus.PENDING);

        ProfessionalProfile profile = createProfile(10L, 1L);

        when(submissionRepository.findById(1L)).thenReturn(Optional.of(submission));
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(submissionRepository.save(submission)).thenReturn(submission);
        when(profileRepository.save(profile)).thenReturn(profile);
        when(documentRepository.findByKycSubmissionId(1L)).thenReturn(Collections.emptyList());

        KycReviewRequest request = new KycReviewRequest(KycSubmissionStatus.APPROVED, "Documents verified");
        kycService.review(admin, 1L, request);

        assertThat(submission.getStatus()).isEqualTo(KycSubmissionStatus.APPROVED);
        assertThat(profile.getVerificationStatus()).isEqualTo(VerificationStatus.VERIFIED);
    }

    @Test
    void review_reject_setsProfileToRejected() {
        User admin = createUser(99L, Role.ADMIN);
        KycSubmission submission = new KycSubmission();
        submission.setId(1L);
        submission.setProfessionalProfileId(10L);
        submission.setStatus(KycSubmissionStatus.PENDING);

        ProfessionalProfile profile = createProfile(10L, 1L);

        when(submissionRepository.findById(1L)).thenReturn(Optional.of(submission));
        when(profileRepository.findById(10L)).thenReturn(Optional.of(profile));
        when(submissionRepository.save(submission)).thenReturn(submission);
        when(profileRepository.save(profile)).thenReturn(profile);
        when(documentRepository.findByKycSubmissionId(1L)).thenReturn(Collections.emptyList());

        KycReviewRequest request = new KycReviewRequest(KycSubmissionStatus.REJECTED, "Documents unclear");
        kycService.review(admin, 1L, request);

        assertThat(submission.getStatus()).isEqualTo(KycSubmissionStatus.REJECTED);
        assertThat(profile.getVerificationStatus()).isEqualTo(VerificationStatus.REJECTED);
        assertThat(submission.getReviewNote()).isEqualTo("Documents unclear");
    }

    @Test
    void review_throwsForbidden_whenNotAdmin() {
        User nonAdmin = createUser(1L, Role.CLIENT);

        assertThatThrownBy(() -> kycService.review(nonAdmin, 1L, new KycReviewRequest(KycSubmissionStatus.APPROVED, null)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).contains("error.forbidden"));
    }
}
