package com.getmytix.notification.controller;

import com.getmytix.notification.dto.NotificationDtos.*;
import com.getmytix.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Inbox endpoints need login; creating notifications is ADMIN-only over REST
 * (normal creation happens via Kafka events, not by users messaging themselves).
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/my")
    public List<NotificationResponse> my(Authentication auth) {
        return notificationService.myNotifications(userId(auth));
    }

    @GetMapping("/my/unread-count")
    public Map<String, Long> unreadCount(Authentication auth) {
        return Map.of("unread", notificationService.unreadCount(userId(auth)));
    }

    @PostMapping
    public ResponseEntity<NotificationResponse> create(@Valid @RequestBody CreateNotificationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                notificationService.create(req.userId(), req.type(), req.title(), req.message()));
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id, Authentication auth) {
        return notificationService.markRead(userId(auth), id);
    }

    private Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
