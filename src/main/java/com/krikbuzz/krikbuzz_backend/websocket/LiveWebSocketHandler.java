
package com.krikbuzz.krikbuzz_backend.websocket;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class LiveWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Map<String, CopyOnWriteArraySet<WebSocketSession>> sessions =
            new ConcurrentHashMap<>();

    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public LiveWebSocketHandler(
            BallRepository ballRepository,
            MatchRepository matchRepository) {

        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
    }

    // Shared lock for simulator, reconnect replay and broadcasting
    public Object lockFor(String matchId) {
        return locks.computeIfAbsent(matchId, key -> new Object());
    }

    // New WebSocket connection
    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        URI uri = session.getUri();

        if (uri == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        Map<String, String> params = parseQuery(uri.getQuery());

        String matchId = params.get("matchId");

        long since;

        try {
            since = Long.parseLong(params.getOrDefault("since", "0"));
        } catch (NumberFormatException exception) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        if (!"demo".equals(matchId) || since < 0) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        Object lock = lockFor(matchId);

        synchronized (lock) {

            Match match = matchRepository.findById(1L).orElse(null);

            if (match == null) {
                session.close(CloseStatus.SERVER_ERROR);
                return;
            }

            // Register session before replaying missed balls.
            sessions.computeIfAbsent(
                    matchId,
                    key -> new CopyOnWriteArraySet<>()
            ).add(session);

            // Replay all missed balls in sequence order.
            List<Ball> missedBalls =
                    ballRepository.findByMatchAndSeqGreaterThanOrderBySeqAsc(
                            match,
                            since
                    );

            for (Ball ball : missedBalls) {
                sendBall(session, ball);
            }
        }
    }

    // Broadcast a saved ball to all connected fans.
    // Call this method while holding lockFor(matchId).
    public void broadcastLocked(String matchId, Ball ball) {

        CopyOnWriteArraySet<WebSocketSession> matchSessions =
                sessions.get(matchId);

        if (matchSessions == null) {
            return;
        }

        for (WebSocketSession session : matchSessions) {
            sendBall(session, ball);
        }
    }

    // Send individual ball event.
    private void sendBall(WebSocketSession session, Ball ball) {

        if (!session.isOpen()) {
            removeSession(session);
            return;
        }

        try {

            Map<String, Object> message = Map.of(
                    "type", "ball",
                    "seq", ball.getSeq(),
                    "innings", ball.getInnings(),
                    "over", ball.getOverNumber(),
                    "ball", ball.getBallNumber(),
                    "runs", ball.getRuns(),
                    "extras", ball.getExtras(),
                    "wicket", ball.isWicket()
            );

            String json = objectMapper.writeValueAsString(message);

            session.sendMessage(new TextMessage(json));

        } catch (IOException exception) {
            removeSession(session);
        }
    }

    // Broadcast chat message to connected fans.
    public void broadcastChat(
            String matchId,
            Map<String, Object> chatData) {

        CopyOnWriteArraySet<WebSocketSession> matchSessions =
                sessions.get(matchId);

        if (matchSessions == null) {
            return;
        }

        try {

            Map<String, Object> message =
                    new java.util.HashMap<>(chatData);

            message.put("type", "chat");

            String json = objectMapper.writeValueAsString(message);

            for (WebSocketSession session : matchSessions) {

                if (!session.isOpen()) {
                    removeSession(session);
                    continue;
                }

                try {
                    session.sendMessage(new TextMessage(json));
                } catch (IOException exception) {
                    removeSession(session);
                }
            }

        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    // Parse query parameters from WebSocket URL.
    private Map<String, String> parseQuery(String query) {

        Map<String, String> result = new ConcurrentHashMap<>();

        if (query == null || query.isBlank()) {
            return result;
        }

        for (String pair : query.split("&")) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2) {
                result.put(parts[0], parts[1]);
            }
        }

        return result;
    }

    // Remove disconnected session from all match groups.
    private void removeSession(WebSocketSession session) {

        sessions.values().forEach(set -> set.remove(session));
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        removeSession(session);
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception) {

        removeSession(session);
    }
}
