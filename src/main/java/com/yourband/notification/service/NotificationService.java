package com.yourband.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourband.notification.model.Notification;
import com.yourband.notification.repository.NotificationRepository;
import com.yourband.notification.request.CreateNotificationRequest;
import com.yourband.notification.response.NotificationResponse;
import com.yourband.notification.response.PageResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final ObjectMapper objectMapper;

    /** userId → sink activo de esa sesión WebSocket */
    private final Map<UUID, Sinks.Many<String>> userSinks = new ConcurrentHashMap<>();

    // ── WebSocket session management ─────────────────────────────────────────

    public Sinks.Many<String> registerSink(UUID userId) {
        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();
        userSinks.put(userId, sink);
        log.info("Usuario {} conectado a notificaciones", userId);
        return sink;
    }

    public void removeSink(UUID userId) {
        Sinks.Many<String> sink = userSinks.remove(userId);
        if (sink != null) {
            sink.tryEmitComplete();
            log.info("Usuario {} desconectado de notificaciones", userId);
        }
    }

    // ── Crear notificación (llamado por be-post y be-band) ───────────────────

    public Mono<NotificationResponse> create(CreateNotificationRequest request) {
        // No notificar si el actor y el destinatario son la misma persona
        if (request.getActorId() != null && request.getActorId().equals(request.getUserId())) {
            return Mono.empty();
        }

        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .type(request.getType())
                .actorId(request.getActorId())
                .entityId(request.getEntityId())
                .entityType(request.getEntityType())
                .message(request.getMessage())
                .read(false)
                .createdAt(LocalDateTime.now())
                .build();

        return repository.save(notification)
                .map(this::toResponse)
                .doOnNext(saved -> pushToUserIfConnected(saved.getUserId(), saved));
    }

    // ── Consultas ────────────────────────────────────────────────────────────

    public Mono<PageResponse<NotificationResponse>> getByUser(UUID userId, int page, int size) {
        int offset = page * size;
        return repository.findByUserIdPaginated(userId, size, offset)
                .map(this::toResponse)
                .collectList()
                .zipWith(repository.countByUserId(userId))
                .map(tuple -> {
                    int totalPages = (int) Math.ceil((double) tuple.getT2() / size);
                    return PageResponse.<NotificationResponse>builder()
                            .content(tuple.getT1())
                            .page(page)
                            .size(size)
                            .totalElements(tuple.getT2())
                            .totalPages(totalPages)
                            .last(page >= totalPages - 1)
                            .build();
                });
    }

    public Mono<Long> getUnreadCount(UUID userId) {
        return repository.countUnreadByUserId(userId);
    }

    public Mono<Void> markAsRead(UUID notificationId, UUID userId) {
        return repository.markAsRead(notificationId, userId);
    }

    public Mono<Void> markAllAsRead(UUID userId) {
        return repository.markAllAsRead(userId);
    }

    // ── Push WebSocket ───────────────────────────────────────────────────────

    private void pushToUserIfConnected(UUID userId, NotificationResponse notification) {
        Sinks.Many<String> sink = userSinks.get(userId);
        if (sink != null) {
            try {
                String json = objectMapper.writeValueAsString(notification);
                Sinks.EmitResult result = sink.tryEmitNext(json);
                if (result.isFailure()) {
                    log.warn("No se pudo pushear notificación al usuario {}: {}", userId, result);
                }
            } catch (JsonProcessingException e) {
                log.error("Error serializando notificación", e);
            }
        }
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .type(n.getType())
                .actorId(n.getActorId())
                .entityId(n.getEntityId())
                .entityType(n.getEntityType())
                .message(n.getMessage())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
