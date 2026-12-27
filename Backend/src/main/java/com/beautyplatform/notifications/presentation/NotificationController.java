package com.beautyplatform.notifications.presentation;

import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.notifications.application.NotificationService;
import com.beautyplatform.notifications.presentation.dto.NotificationResponse;
import com.beautyplatform.users.domain.User;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getMyNotifications(
            @CurrentUser User user, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.getMyNotifications(user, pageable)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> countUnread(@CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.countUnread(user)));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @CurrentUser User user, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.markAsRead(user, id)));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(@CurrentUser User user) {
        notificationService.markAllAsRead(user);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
