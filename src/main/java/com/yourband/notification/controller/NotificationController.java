package com.yourband.notification.controller;

import com.yourband.notification.request.CreateNotificationRequest;
import com.yourband.notification.response.NotificationResponse;
import com.yourband.notification.response.PageResponse;
import com.yourband.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** Endpoint interno — llamado por be-post y be-band */
    @PostMapping("/internal")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<NotificationResponse> create(@RequestBody CreateNotificationRequest request) {
        return notificationService.create(request)
                .switchIfEmpty(Mono.empty());
    }

    /** Notificaciones del usuario autenticado */
    @GetMapping
    public Mono<PageResponse<NotificationResponse>> getMyNotifications(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return notificationService.getByUser(userId, page, size);
    }

    /** Cantidad de notificaciones no leídas */
    @GetMapping("/unread-count")
    public Mono<Long> getUnreadCount(@RequestHeader("X-User-Id") UUID userId) {
        return notificationService.getUnreadCount(userId);
    }

    /** Marcar una notificación como leída */
    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> markAsRead(
            @PathVariable UUID id,
            @RequestHeader("X-User-Id") UUID userId) {
        return notificationService.markAsRead(id, userId);
    }

    /** Marcar todas como leídas */
    @PatchMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> markAllAsRead(@RequestHeader("X-User-Id") UUID userId) {
        return notificationService.markAllAsRead(userId);
    }
}
