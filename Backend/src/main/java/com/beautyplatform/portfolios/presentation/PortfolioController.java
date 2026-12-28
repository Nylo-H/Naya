package com.beautyplatform.portfolios.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.portfolios.application.PortfolioService;
import com.beautyplatform.portfolios.presentation.dto.CreatePortfolioItemRequest;
import com.beautyplatform.portfolios.presentation.dto.PortfolioItemResponse;
import com.beautyplatform.portfolios.presentation.dto.UpdatePortfolioItemRequest;
import com.beautyplatform.services.domain.ServiceCategory;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @PostMapping("/v1/portfolios")
    public ResponseEntity<ApiResponse<PortfolioItemResponse>> create(
            @CurrentUser User user, @Valid @RequestBody CreatePortfolioItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(portfolioService.create(user, request)));
    }

    @GetMapping("/v1/portfolios/{id}")
    public ResponseEntity<ApiResponse<PortfolioItemResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.getById(id)));
    }

    @PutMapping("/v1/portfolios/{id}")
    public ResponseEntity<ApiResponse<PortfolioItemResponse>> update(
            @CurrentUser User user, @PathVariable Long id,
            @Valid @RequestBody UpdatePortfolioItemRequest request) {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.update(user, id, request)));
    }

    @DeleteMapping("/v1/portfolios/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@CurrentUser User user, @PathVariable Long id) {
        portfolioService.delete(user, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/v1/professionals/{profileId}/portfolio")
    public ResponseEntity<ApiResponse<Page<PortfolioItemResponse>>> listByProfile(
            @PathVariable Long profileId,
            @RequestParam(required = false) ServiceCategory category,
            Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listByProfile(profileId, category, pageable)));
    }
}
