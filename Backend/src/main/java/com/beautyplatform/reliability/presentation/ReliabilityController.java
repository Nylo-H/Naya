package com.beautyplatform.reliability.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.reliability.application.ReliabilityService;
import com.beautyplatform.reliability.domain.ReliabilityEvent;
import com.beautyplatform.reliability.presentation.dto.ReliabilityResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReliabilityController {

    private final ReliabilityService reliabilityService;

    public ReliabilityController(ReliabilityService reliabilityService) {
        this.reliabilityService = reliabilityService;
    }

    @GetMapping("/v1/professionals/{id}/reliability")
    public ResponseEntity<ApiResponse<ReliabilityResponse>> getScore(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reliabilityService.getScore(id)));
    }

    @GetMapping("/v1/professionals/{id}/reliability/history")
    public ResponseEntity<ApiResponse<List<ReliabilityEvent>>> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reliabilityService.getHistory(id)));
    }
}
