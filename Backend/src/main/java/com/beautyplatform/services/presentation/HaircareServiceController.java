package com.beautyplatform.services.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.services.application.HaircareServiceService;
import com.beautyplatform.services.domain.ServiceCategory;
import com.beautyplatform.services.domain.ServiceProviderType;
import com.beautyplatform.services.presentation.dto.CreateServiceRequest;
import com.beautyplatform.services.presentation.dto.ServiceResponse;
import com.beautyplatform.services.presentation.dto.UpdateServiceRequest;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/services")
public class HaircareServiceController {

    private final HaircareServiceService haircareServiceService;

    public HaircareServiceController(HaircareServiceService haircareServiceService) {
        this.haircareServiceService = haircareServiceService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceResponse>> create(
            @CurrentUser User user, @Valid @RequestBody CreateServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(haircareServiceService.create(user, request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(haircareServiceService.getById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceResponse>> update(
            @CurrentUser User user, @PathVariable Long id,
            @Valid @RequestBody UpdateServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(haircareServiceService.update(user, id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@CurrentUser User user, @PathVariable Long id) {
        haircareServiceService.delete(user, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ServiceResponse>>> list(
            @RequestParam(required = false) ServiceProviderType providerType,
            @RequestParam(required = false) Long providerId,
            @RequestParam(required = false) ServiceCategory category,
            Pageable pageable) {
        if (category != null) {
            return ResponseEntity.ok(ApiResponse.success(haircareServiceService.listByCategory(category, pageable)));
        }
        if (providerType != null && providerId != null) {
            return ResponseEntity.ok(ApiResponse.success(haircareServiceService.listByProvider(providerType, providerId, pageable)));
        }
        return ResponseEntity.ok(ApiResponse.success(Page.empty(pageable)));
    }
}
