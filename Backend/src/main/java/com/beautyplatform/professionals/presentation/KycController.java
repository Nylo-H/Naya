package com.beautyplatform.professionals.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.professionals.application.KycService;
import com.beautyplatform.professionals.presentation.dto.KycReviewRequest;
import com.beautyplatform.professionals.presentation.dto.KycSubmissionRequest;
import com.beautyplatform.professionals.presentation.dto.KycSubmissionResponse;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class KycController {

    private final KycService kycService;

    public KycController(KycService kycService) {
        this.kycService = kycService;
    }

    @PostMapping("/v1/professionals/me/kyc")
    public ResponseEntity<ApiResponse<KycSubmissionResponse>> submit(
            @CurrentUser User user,
            @Valid @RequestBody KycSubmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(kycService.submit(user, request)));
    }

    @GetMapping("/v1/professionals/me/kyc")
    public ResponseEntity<ApiResponse<KycSubmissionResponse>> getMySubmission(@CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(kycService.getMySubmission(user)));
    }

    @GetMapping("/v1/admin/kyc")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<KycSubmissionResponse>>> listPending(
            @CurrentUser User user, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(kycService.listPending(pageable)));
    }

    @PatchMapping("/v1/admin/kyc/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<KycSubmissionResponse>> review(
            @CurrentUser User user,
            @PathVariable Long id,
            @Valid @RequestBody KycReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success(kycService.review(user, id, request)));
    }
}
