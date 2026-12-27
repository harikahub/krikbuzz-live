
# Krikbuzz Live - Architecture

## 1. System Overview

Krikbuzz Live is a full-stack cricket match application.

The frontend communicates with the Spring Boot backend using REST APIs and WebSocket connections. MySQL stores users, matches, deliveries, predictions and chat messages.

## 2. Architecture Diagram

```mermaid
flowchart TD
    A[Browser - HTML CSS JavaScript]
    B[REST API Controllers]
    C[WebSocket Handler]
    D[Spring Security and JWT]
    E[Service Layer]
    F[Spring Data JPA]
    G[(MySQL Database)]
    H[Ball Simulator]
    I[Commentary Service]
    J[Prediction Service]
    K[Chat and Ask Match Services]

    A --> B
    A <--> C
    B --> D
    D --> E
    E --> F
    F <--> G
    H --> E
    H --> C
    H --> I
    E --> J
    E --> K
```

## 3. Backend Layers

- **Controller:** Handles HTTP requests and responses.
- **Security:** JWT authentication, password encoding and role-based authorization.
- **Service:** Contains match, scoreboard, prediction, chat and commentary logic.
- **Repository:** Uses Spring Data JPA to access MySQL.
- **Entity:** Represents database tables.
- **Simulator:** Generates demo cricket deliveries automatically.
- **WebSocket:** Sends live updates and supports reconnect replay.

## 4. Data Model

### User
Stores user ID, name, email, encrypted password and role.

### Match
Stores teams, match status and innings scoreboard information.

### Ball
Stores match ID, sequence number, innings, over, ball number, runs, extras, wicket and legal-delivery status.

### Prediction
Stores user, match, innings, over, selected bucket and awarded points.

### ChatMessage
Stores match, user, message, moderation status and creation time.

## 5. Live Delivery Flow

1. The simulator generates a delivery.
2. The delivery receives an increasing sequence number.
3. The delivery is saved in MySQL.
4. WebSocket broadcasts the delivery to connected clients.
5. Commentary is generated asynchronously.
6. Reconnecting clients request deliveries after their last received sequence number.

## 6. Authentication and Authorization

- Passwords are encoded using BCrypt.
- Login returns a JWT token.
- Protected API requests require a Bearer token.
- FAN and ADMIN roles are enforced by Spring Security.
- Manual match simulation is restricted to ADMIN.

## 7. Prediction Scoring

Users predict the next-over runs bucket:

- 0-5
- 6-10
- 11+

Scoring:
- Exact bucket: 10 points.
- Adjacent bucket: 3 points.
- Other bucket: 0 points.

Predictions are locked when the over starts.

## 8. Chat and Match Questions

- Chat messages are stored in MySQL.
- Rule-based profanity filtering rejects abusive messages.
- Rate limiting allows up to five messages within ten seconds.
- Ask the Match uses stored match data and refuses unsupported questions.

## 9. Design Trade-offs and Limitations

- MySQL provides relational storage for match and user data.
- WebSocket provides low-latency delivery updates.
- Commentary generation runs asynchronously to avoid delaying delivery broadcasts.
- Chat rate limiting currently uses in-memory storage.
- Commentary, moderation and Ask the Match currently use local rule-based logic, not an external generative AI model.
- The demo simulator uses generated cricket data and is not connected to a real cricket data provider.
- Redis-based multi-instance broadcasting is not currently implemented.

## 10. Future Improvements

- Integrate an AI model for commentary and moderation.
- Add Redis Pub/Sub for multi-instance WebSocket broadcasting.
- Integrate a verified live cricket data provider.
- Add innings summaries and push notifications.
- Add persistent rate limiting.
