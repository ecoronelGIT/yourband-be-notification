package com.yourband.notification.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class NotificationResponse {
    private UUID id;
    private UUID userId;
    private String type;
    private UUID actorId;
    private UUID entityId;
    private String entityType;
    private String message;
    private boolean read;
    private LocalDateTime createdAt;
}
