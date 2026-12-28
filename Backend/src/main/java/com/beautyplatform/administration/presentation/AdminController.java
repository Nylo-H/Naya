package com.beautyplatform.administration.presentation;

import com.beautyplatform.administration.application.AdminService;
import com.beautyplatform.administration.domain.AuditLog;
import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.professionals.domain.VerificationStatus;
import com.beautyplatform.reviews.domain.ReviewStatus;
import com.beautyplatform.users.domain.User;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<User>>> listUsers(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listUsers(pageable)));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<Void>> updateUserStatus(
            @CurrentUser User admin, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String action = body.get("action");
        if ("SUSPEND".equalsIgnoreCase(action)) {
            adminService.suspendUser(admin, id);
        } else if ("REACTIVATE".equalsIgnoreCase(action)) {
            adminService.reactivateUser(admin, id);
        } else {
            throw new BusinessException("admin.invalid_action", ErrorCode.BAD_REQUEST);
        }
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PatchMapping("/professionals/{id}/verification")
    public ResponseEntity<ApiResponse<Void>> verifyProfessional(
            @CurrentUser User admin, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        VerificationStatus status = VerificationStatus.valueOf(body.get("status"));
        adminService.verifyProfessional(admin, id, status, body.get("reason"));
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PatchMapping("/salons/{id}/verification")
    public ResponseEntity<ApiResponse<Void>> verifySalon(
            @CurrentUser User admin, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        VerificationStatus status = VerificationStatus.valueOf(body.get("status"));
        adminService.verifySalon(admin, id, status);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @PatchMapping("/reviews/{id}/status")
    public ResponseEntity<ApiResponse<Void>> moderateReview(
            @CurrentUser User admin, @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        ReviewStatus status = ReviewStatus.valueOf(body.get("status"));
        adminService.moderateReview(admin, id, status);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<Page<Booking>>> listBookings(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listBookings(pageable)));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> listAuditLogs(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(adminService.listAuditLogs(pageable)));
    }
}
