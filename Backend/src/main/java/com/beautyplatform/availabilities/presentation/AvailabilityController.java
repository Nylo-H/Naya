package com.beautyplatform.availabilities.presentation;

import com.beautyplatform.availabilities.application.AvailabilityService;
import com.beautyplatform.availabilities.domain.AvailabilityException;
import com.beautyplatform.availabilities.presentation.dto.AvailabilityExceptionRequest;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import com.beautyplatform.availabilities.presentation.dto.WeeklyScheduleRequest;
import com.beautyplatform.availabilities.presentation.dto.WeeklyScheduleResponse;
import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @PutMapping("/{providerType}/{providerId}/schedule")
    public ResponseEntity<ApiResponse<WeeklyScheduleResponse>> setSchedule(
            @CurrentUser User user,
            @PathVariable String providerType, @PathVariable Long providerId,
            @Valid @RequestBody WeeklyScheduleRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                availabilityService.setSchedule(user, providerType, providerId, request)));
    }

    @GetMapping("/{providerType}/{providerId}/schedule")
    public ResponseEntity<ApiResponse<WeeklyScheduleResponse>> getSchedule(
            @PathVariable String providerType, @PathVariable Long providerId) {
        return ResponseEntity.ok(ApiResponse.success(
                availabilityService.getSchedule(providerType, providerId)));
    }

    @PostMapping("/{providerType}/{providerId}/exceptions")
    public ResponseEntity<ApiResponse<AvailabilityException>> addException(
            @CurrentUser User user,
            @PathVariable String providerType, @PathVariable Long providerId,
            @Valid @RequestBody AvailabilityExceptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                availabilityService.addException(user, providerType, providerId, request)));
    }

    @GetMapping("/{providerType}/{providerId}/slots")
    public ResponseEntity<ApiResponse<List<AvailableSlotResponse>>> getAvailableSlots(
            @PathVariable String providerType, @PathVariable Long providerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "60") int duration) {
        return ResponseEntity.ok(ApiResponse.success(
                availabilityService.getAvailableSlots(providerType, providerId, date, duration)));
    }
}
