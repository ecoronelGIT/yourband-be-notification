# yourband-be-notification

Microservicio de notificaciones en tiempo real para la plataforma **YourBand** — red social para músicos.

## ¿Qué hace?

- Recibe eventos de otros microservicios (likes, comentarios, nuevos seguidores, nuevos posts)
- Entrega notificaciones en tiempo real al usuario vía **WebSocket**
- Expone API REST para consultar, paginar y marcar como leídas
- Evita auto-notificaciones (no notifica si el actor es el mismo usuario)

## Arquitectura general

```mermaid
graph TD
    BAND[be-band] -->|POST /internal| NOTIF[yourband-be-notification<br/>:8085]
    POST[be-post] -->|POST /internal| NOTIF
    NOTIF --> DB[(PostgreSQL<br/>:5437)]
    NOTIF -->|WebSocket push| FE[yourband-fe<br/>Angular]
    FE -->|GET REST| GW[Gateway :8080]
    GW -->|/notification/**| NOTIF
```

## Flujo de una notificación

```mermaid
sequenceDiagram
    participant POST as be-post
    participant NOTIF as be-notification
    participant WS as WebSocket Sink
    participant FE as Angular (usuario)

    POST->>NOTIF: POST /notification/v1/notifications/internal
    NOTIF->>NOTIF: Verificar actorId != userId
    NOTIF->>DB: INSERT notification
    NOTIF->>WS: push al sink del usuario
    WS-->>FE: mensaje WebSocket (JSON)
    FE->>FE: Actualiza badge + panel
```

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 21 | Lenguaje |
| Spring Boot 3.3.5 | Framework principal |
| Spring WebFlux | API reactiva (non-blocking) |
| Spring Data R2DBC | Persistencia reactiva |
| Project Reactor (Sinks) | Streams WebSocket por usuario |
| PostgreSQL 16 | Base de datos (puerto 5437) |
| Lombok | Reducción de boilerplate |
| Maven | Build tool |

## Endpoints REST

| Método | Ruta | Descripción | Auth |
|---|---|---|---|
| `POST` | `/v1/notifications/internal` | Crear notificación (uso interno) | Sin auth |
| `GET` | `/v1/notifications` | Listar notificaciones del usuario | X-User-Id |
| `GET` | `/v1/notifications/unread-count` | Cantidad de no leídas | X-User-Id |
| `PATCH` | `/v1/notifications/{id}/read` | Marcar una como leída | X-User-Id |
| `PATCH` | `/v1/notifications/read-all` | Marcar todas como leídas | X-User-Id |

## WebSocket

```
ws://localhost:8080/api/notification/ws/notifications?token=<JWT>
```

El token JWT se pasa como query param porque los navegadores no soportan headers en conexiones WebSocket.
Cada usuario tiene su propio `Sinks.Many<String>` (unicast) en memoria.

## Tipos de notificación

| Tipo | Descripción |
|---|---|
| `POST_LIKED` | Alguien le dio like a un post de tu banda |
| `POST_COMMENTED` | Alguien comentó un post de tu banda |
| `BAND_NEW_FOLLOWER` | Alguien siguió tu banda |
| `BAND_NEW_POST` | Una banda que seguís publicó algo nuevo |
| `BAND_MEMBER_ADDED` | Fuiste agregado como miembro de una banda |

## Modelo de datos

```mermaid
erDiagram
    notifications {
        uuid id PK
        uuid user_id
        string type
        uuid actor_id
        uuid entity_id
        string entity_type
        string message
        boolean read
        timestamp created_at
    }
```

## Configuración

```properties
server.port=8085
spring.webflux.base-path=/notification
spring.r2dbc.url=r2dbc:postgresql://localhost:5437/yourband_notification_db
```

## Cómo correr

```bash
mvn spring-boot:run
```

Requiere PostgreSQL corriendo en el puerto `5437`. Podés levantarlo con:

```bash
docker-compose up postgres-notification -d
```
