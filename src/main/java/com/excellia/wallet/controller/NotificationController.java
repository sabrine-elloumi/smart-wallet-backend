package com.excellia.wallet.controller;

import com.excellia.wallet.dto.NotificationDto;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Gestion des notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Liste paginée des notifications")
    public ResponseEntity<Page<NotificationDto>> getNotifications(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(notificationService.getUserNotifications(user, PageRequest.of(page, size)));
    }

    @GetMapping("/unread")
    @Operation(summary = "Notifications non lues")
    public ResponseEntity<List<NotificationDto>> getUnread(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(notificationService.getUnreadNotifications(user));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Marquer comme lue")
    public ResponseEntity<NotificationDto> markAsRead(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(notificationService.markAsRead(user, UUID.fromString(id)));
    }

    @PutMapping("/read-all")
    @Operation(summary = "Marquer toutes comme lues")
    public ResponseEntity<Map<String, String>> markAllAsRead(@AuthenticationPrincipal User user) {
        notificationService.markAllAsRead(user);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Toutes les notifications ont été marquées comme lues");
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une notification")
    public ResponseEntity<Void> deleteNotification(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        notificationService.deleteNotification(user, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
