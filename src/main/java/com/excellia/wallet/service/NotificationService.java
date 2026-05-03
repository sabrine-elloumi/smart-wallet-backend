package com.excellia.wallet.service;

import com.excellia.wallet.dto.NotificationDto;
import com.excellia.wallet.entity.Notification;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public Notification sendNotification(UUID userId, String type, String title, String body) {
        Notification notification = Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .body(body)
                .isRead(false)
                .build();
        Notification saved = notificationRepository.save(notification);
        log.info("Notification envoyée à {} - type: {}", userId, type);
        return saved;
    }

    public Page<NotificationDto> getUserNotifications(User user, Pageable pageable) {
        return notificationRepository.findByUserIdOrderBySentAtDesc(user.getId(), pageable)
                .map(NotificationDto::fromEntity);
    }

    public List<NotificationDto> getUnreadNotifications(User user) {
        return notificationRepository.findByUserIdAndIsReadFalseOrderBySentAtDesc(user.getId())
                .stream().map(NotificationDto::fromEntity).collect(Collectors.toList());
    }

    public long countUnread(UUID userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public NotificationDto markAsRead(User user, UUID id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification non trouvée"));

        if (!notification.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification non trouvée");
        }

        notification.setIsRead(true);
        notification.setReadAt(LocalDateTime.now());
        return NotificationDto.fromEntity(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllAsRead(User user) {
        List<Notification> unread = notificationRepository
                .findByUserIdAndIsReadFalseOrderBySentAtDesc(user.getId());
        LocalDateTime now = LocalDateTime.now();
        unread.forEach(n -> {
            n.setIsRead(true);
            n.setReadAt(now);
        });
        notificationRepository.saveAll(unread);
    }

    @Transactional
    public void deleteNotification(User user, UUID id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification non trouvée"));

        if (!notification.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification non trouvée");
        }

        notificationRepository.delete(notification);
    }
}
