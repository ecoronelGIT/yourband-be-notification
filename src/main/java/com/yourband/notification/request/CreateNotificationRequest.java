package com.yourband.notification.request;

import lombok.Data;

import java.util.UUID;

/**
 * Usado internamente por be-post y be-band para crear notificaciones.
 */
@Data
public class CreateNotificationRequest {
    private UUID userId;       // destinatario
    private String type;       // NotificationType
    private UUID actorId;      // quien disparó la acción
    private UUID entityId;     // post/banda relacionada
    private String entityType; // "POST", "BAND"
    private String message;
}
