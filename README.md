# Krikbuzz Live 🏏

A real-time cricket match centre built with Java, Spring Boot, MySQL, WebSocket, HTML, CSS and JavaScript.

**Live Demo:** https://krikbuzz-live-ezu7.onrender.com

**Health Check:** https://krikbuzz-live-ezu7.onrender.com/api/health

## Features

- User signup and login with JWT authentication.
- FAN and ADMIN role-based access control.
- Live cricket scoreboard with runs, wickets, overs and run rate.
- Ball-by-ball feed with automatically increasing sequence numbers.
- WebSocket live updates and reconnect support with missed-ball replay.
- Over-based predictions with points and leaderboard.
- Live chat with profanity filtering and message rate limiting.
- Ball commentary generated asynchronously using local rule-based logic.
- Ask the Match endpoint that answers using stored match data.
- Responsive frontend for desktop and mobile.

## Technology Stack

**Backend**
- Java 24
- Spring Boot
- Spring Security
- Spring Data JPA
- JWT Authentication
- WebSocket
- Maven

**Database**
- MySQL 8

**Frontend**
- HTML
- CSS
- JavaScript

## Project Structure

```text
krikbuzz-backend/
├── src/main/java/com/krikbuzz/krikbuzz_backend/
│   ├── config/
│   ├── controller/
│   ├── entity/
│   ├── repository/
│   ├── security/
│   ├── service/
│   ├── simulator/
│   └── websocket/
├── src/main/resources/
│   └── static/
│       ├── index.html
│       ├── css/
│       └── js/
├── .env.example
├── .gitignore
└── README.md
```

## Prerequisites

- Java 24
- MySQL 8
- Eclipse IDE or another Java IDE
- Git

## Setup Instructions

1. Clone the repository:

```bash
git clone https://github.com/harikahub/krikbuzz-live.git
```

2. Open the backend project in Eclipse.

3. Create a MySQL database:

```sql
CREATE DATABASE krikbuzz_db;
```

4. Configure the following environment variables in your IDE Run Configuration:

```text
DB_URL=jdbc:mysql://localhost:3306/krikbuzz_db
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
JWT_SECRET=your_random_secret_of_at_least_32_characters
PORT=8080
```

5. Run `KrikbuzzBackendApplication.java` as a Java Application.

6. Open the application:

```text
http://localhost:8080
```

7. Verify backend health:

```text
http://localhost:8080/api/health
```

Expected response:

```json
{"status":"ok"}
```

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/signup` | Register a user |
| POST | `/api/auth/login` | Login |
| GET | `/api/health` | Health check |
| GET | `/api/matches` | Get matches |
| GET | `/api/matches/{id}/balls?since={seq}` | Get ball feed |
| POST | `/api/matches/{id}/predictions` | Submit prediction |
| GET | `/api/matches/{id}/leaderboard` | Get leaderboard |
| POST | `/api/matches/{id}/chat` | Send chat message |
| GET | `/api/matches/{id}/chat` | Get chat messages |
| POST | `/api/matches/{id}/ask` | Ask the Match |
| POST | `/api/matches/{id}/simulate` | Admin ball simulation |
| WebSocket | `/ws?matchId=demo&since={seq}` | Live updates |

Protected endpoints require a Bearer JWT token.

## Demo and Implementation Notes

- The demo match uses India vs Australia.
- The ball simulator generates a delivery every 3 seconds.
- Only ADMIN users can access the manual simulation endpoint.
- Prediction scoring: 10 points for an exact bucket and 3 points for an adjacent bucket.
- Chat applies rule-based profanity filtering and rate limiting.
- Commentary and Ask the Match currently use local rule-based logic. They do not use an external generative AI API.

## Feature Status

| Feature | Status |
|---|---|
| User Signup and Login | Implemented |
| JWT Authentication | Implemented |
| Role-Based Access | Implemented |
| Live Scoreboard | Implemented |
| Ball-by-Ball Updates | Implemented |
| WebSocket Updates | Implemented |
| Over Predictions | Implemented |
| Leaderboard | Implemented |
| Fan Chat | Implemented |
| Rule-Based Commentary | Implemented |
| Ask the Match | Implemented |
| Responsive Frontend | Implemented |

## Testing

The following have been tested:

- Signup and login.
- FAN and ADMIN role enforcement.
- Match creation and ball simulation.
- Automatic scoreboard updates.
- Prediction submission and scoring.
- Chat validation, profanity filtering and rate limiting.
- Commentary generation.
- Ask the Match responses and unknown-question refusal.
- Backend health endpoint.
- Cloud deployment and database connection.

## Test Login

- Open the live demo URL.
- Use the Sign Up option to create a FAN account.
- Log in with the account you created.
- No public ADMIN test credentials are provided.

## AI Usage Log

- AI assistance was used during development for coding guidance, debugging, documentation and problem-solving.
- Match commentary and Ask the Match use locally implemented rule-based logic.
- No external generative AI API is used at runtime.

## Security

- Passwords are stored using BCrypt.
- JWT authentication protects secured endpoints.
- Secrets are configured through environment variables.
- Never commit actual passwords, JWT secrets or `.env` files.

## Author

Developed by Harika Akula.
Built as a project for the AccioJob India AI Open competition.
