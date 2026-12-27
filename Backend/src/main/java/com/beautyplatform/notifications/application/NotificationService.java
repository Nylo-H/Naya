package com.beautyplatform.notifications.application;

import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.notifications.domain.Notification;
import com.beautyplatform.notifications.domain.NotificationRepository;
import com.beautyplatform.notifications.domain.NotificationType;
import com.beautyplatform.notifications.presentation.dto.NotificationResponse;
import com.beautyplatform.users.domain.User;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notify(Long userId, NotificationType type, String title, String message, String sourceId) {
        if (sourceId != null && notificationRepository.existsByUserIdAndTypeAndSourceId(userId, type, sourceId)) {
            return;
        }
        try {
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType(type);
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setSourceId(sourceId);
            notificationRepository.save(notification);
        } catch (DataIntegrityViolationException e) {
            // Race condition — idempotent, ignore
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(User user, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public Map<String, Long> countUnread(User user) {
        return Map.of("count", notificationRepository.countByUserIdAndReadFalse(user.getId()));
    }

    public NotificationResponse markAsRead(User user, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));
        if (!notification.getUserId().equals(user.getId())) {
            throw new BusinessException("notification.access_denied", ErrorCode.FORBIDDEN);
        }
        notification.setRead(true);
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    public void markAllAsRead(User user) {
        notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), Pageable.unpaged())
                .forEach(n -> { n.setRead(true); notificationRepository.save(n); });
    }
}
