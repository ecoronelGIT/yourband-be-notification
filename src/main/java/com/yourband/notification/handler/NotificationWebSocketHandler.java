package com.yourband.notification.handler;

import com.yourband.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.util.UUID;

@Component
public class NotificationWebSocketHandler implements WebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(NotificationWebSocketHandler.class);

    private final NotificationService notificationService;

    public NotificationWebSocketHandler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String userIdStr = session.getHandshakeInfo().getHeaders().getFirst("X-User-Id");

        if (userIdStr == null) {
            log.warn("WebSocket rechazado: falta X-User-Id");
            return session.close();
        }

        UUID userId = UUID.fromString(userIdStr);
        Sinks.Many<String> sink = notificationService.registerSink(userId);

        // Recibe pings del cliente (keep-alive), los ignora
        Mono<Void> incoming = session.receive()
                .doFinally(signal -> notificationService.removeSink(userId))
                .then();

        // Envía notificaciones al cliente
        Mono<Void> outgoing = session.send(
                sink.asFlux().map(session::textMessage)
        );

        return Mono.zip(incoming, outgoing).then();
    }
}
