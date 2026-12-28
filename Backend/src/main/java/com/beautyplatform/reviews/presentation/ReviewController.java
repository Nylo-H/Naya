package com.beautyplatform.reviews.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.reviews.application.ReviewService;
import com.beautyplatform.reviews.presentation.dto.CreateReviewRequest;
import com.beautyplatform.reviews.presentation.dto.ReviewResponse;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/v1/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> create(
            @CurrentUser User user, @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(reviewService.create(user, request)));
    }

    @GetMapping("/v1/professionals/{id}/reviews")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> listByProfessional(
            @PathVariable Long id, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.listByProfessional(id, pageable)));
    }

    @GetMapping("/v1/professionals/{id}/reviews/average")
    public ResponseEntity<ApiResponse<Double>> getAverageRating(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getAverageRating(id)));
    }
}
