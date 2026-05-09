# yourband-be-notification

Real-time notification microservice for the **YourBand** platform — a social network for musicians.

## What does it do?

- Receives events from other microservices (likes, comments, new followers, new posts)
- Delivers notifications in real time to users via **WebSocket**
- Exposes a REST API to list, paginate, and mark notifications as read
- Prevents self-notifications (does not notify if the actor is the same user)

## Architecture

```mermaid
graph TD
    BAND[be-band] -->|POST /internal| NOTIF[yourband-be-notification<br/>:8085]
    POST[be-post] -->|POST /internal| NOTIF
    NOTIF --> DB[(PostgreSQL<br/>:5437)]
    NOTIF -->|WebSocket push| FE[yourband-fe<br/>Angular]
    FE -->|GET REST| GW[Gateway :8080]
    GW -->|/notification/**| NOTIF
```

## Notification Flow

```mermaid
sequenceDiagram
    participant POST as be-post
    participant NOTIF as be-notification
    participant WS as WebSocket Sink
    participant FE as Angular (user)

    POST->>NOTIF: POST /notification/v1/notifications/internal
    NOTIF->>NOTIF: Check actorId != userId
    NOTIF->>DB: INSERT notification
    NOTIF->>WS: push to user sink
    WS-->>FE: WebSocket message (JSON)
    FE->>FE: Update badge + notification panel
```

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Language |
| Spring Boot 3.3.5 | Main framework |
| Spring WebFlux | Reactive API (non-blocking) |
| Spring Data R2DBC | Reactive persistence |
| Project Reactor (Sinks) | Per-user WebSocket streams |
| PostgreSQL 16 | Database (port 5437) |
| Lombok | Boilerplate reduction |
| Maven | Build tool |

## REST Endpoints

| Method | Path | Description | Auth |
|---|---|---|---|
| `POST` | `/v1/notifications/internal` | Create notification (internal use) | No auth |
| `GET` | `/v1/notifications` | List user notifications | X-User-Id |
| `GET` | `/v1/notifications/unread-count` | Get unread count | X-User-Id |
| `PATCH` | `/v1/notifications/{id}/read` | Mark one as read | X-User-Id |
| `PATCH` | `/v1/notifications/read-all` | Mark all as read | X-User-Id |

## WebSocket

```
ws://localhost:8080/api/notification/ws/notifications?token=<JWT>
```

The JWT token is passed as a query parameter because browsers do not support custom headers in WebSocket connections. Each user has their own in-memory `Sinks.Many<String>` (unicast).

## Notification Types

| Type | Description |
|---|---|
| `POST_LIKED` | Someone liked a post from your band |
| `POST_COMMENTED` | Someone commented on a post from your band |
| `BAND_NEW_FOLLOWER` | Someone followed your band |
| `BAND_NEW_POST` | A band you follow published a new post |
| `BAND_MEMBER_ADDED` | You were added as a member of a band |

## Data Model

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

## Configuration

```properties
server.port=8085
spring.webflux.base-path=/notification
spring.r2dbc.url=r2dbc:postgresql://localhost:5437/yourband_notification_db
```

## Running locally

```bash
mvn spring-boot:run
```

Requires PostgreSQL running on port `5437`. Start it with:

```bash
docker-compose up postgres-notification -d
```
