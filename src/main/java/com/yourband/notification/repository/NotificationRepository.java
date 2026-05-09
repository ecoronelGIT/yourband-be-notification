package com.yourband.notification.repository;

import com.yourband.notification.model.Notification;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface NotificationRepository extends ReactiveCrudRepository<Notification, UUID> {

    @Query("SELECT * FROM notifications WHERE user_id = :userId ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<Notification> findByUserIdPaginated(UUID userId, int limit, int offset);

    @Query("SELECT COUNT(*) FROM notifications WHERE user_id = :userId")
    Mono<Long> countByUserId(UUID userId);

    @Query("SELECT COUNT(*) FROM notifications WHERE user_id = :userId AND read = false")
    Mono<Long> countUnreadByUserId(UUID userId);

    @Modifying
    @Query("UPDATE notifications SET read = true WHERE id = :id AND user_id = :userId")
    Mono<Void> markAsRead(UUID id, UUID userId);

    @Modifying
    @Query("UPDATE notifications SET read = true WHERE user_id = :userId")
    Mono<Void> markAllAsRead(UUID userId);
}
