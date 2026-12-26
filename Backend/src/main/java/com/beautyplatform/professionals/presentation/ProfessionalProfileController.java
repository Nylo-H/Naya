package com.beautyplatform.professionals.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.professionals.application.ProfessionalProfileService;
import com.beautyplatform.professionals.domain.ProfessionalStatus;
import com.beautyplatform.professionals.presentation.dto.CreateProfessionalProfileRequest;
import com.beautyplatform.professionals.presentation.dto.ProfessionalProfileResponse;
import com.beautyplatform.professionals.presentation.dto.UpdateProfessionalProfileRequest;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/professionals")
public class ProfessionalProfileController {

    private final ProfessionalProfileService service;

    public ProfessionalProfileController(ProfessionalProfileService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProfessionalProfileResponse>> create(
            @CurrentUser User user,
            @Valid @RequestBody CreateProfessionalProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service.create(user, request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProfessionalProfileResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.getById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProfessionalProfileResponse>>> list(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.list(pageable)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProfessionalProfileResponse>> update(
            @CurrentUser User user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProfessionalProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(service.update(user, id, request)));
    }

    @PatchMapping("/me/status")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @CurrentUser User user,
            @RequestParam ProfessionalStatus newStatus) {
        service.updateStatus(user, newStatus);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
