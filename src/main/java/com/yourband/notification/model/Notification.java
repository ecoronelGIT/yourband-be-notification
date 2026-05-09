package com.yourband.notification.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("notifications")
public class Notification {

    @Id
    private UUID id;

    @Column("user_id")
    private UUID userId;

    @Column("type")
    private String type;

    @Column("actor_id")
    private UUID actorId;

    @Column("entity_id")
    private UUID entityId;

    @Column("entity_type")
    private String entityType;

    @Column("message")
    private String message;

    @Column("read")
    @Builder.Default
    private boolean read = false;

    @Column("created_at")
    private LocalDateTime createdAt;
}
