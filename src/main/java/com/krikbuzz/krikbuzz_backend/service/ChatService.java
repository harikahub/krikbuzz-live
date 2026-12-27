
package com.krikbuzz.krikbuzz_backend.service;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.krikbuzz_backend.entity.ChatMessage;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.entity.User;
import com.krikbuzz.krikbuzz_backend.repository.ChatMessageRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;
import com.krikbuzz.krikbuzz_backend.repository.UserRepository;
import com.krikbuzz.krikbuzz_backend.websocket.LiveWebSocketHandler;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final LiveWebSocketHandler liveWebSocketHandler;

    private final Map<Long, Deque<LocalDateTime>> messageTimestamps =
            new ConcurrentHashMap<>();

    private static final int MAX_MESSAGES = 5;
    private static final int WINDOW_SECONDS = 10;

    private static final Set<String> BLOCKED_WORDS = Set.of(
            "fuck",
            "fucking",
            "shit",
            "bitch",
            "bastard",
            "asshole",
            "motherfucker",
            "bullshit",
            "dickhead",
            "cunt"
    );

    private static final Pattern NON_LETTERS = Pattern.compile("[^a-z0-9]");

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            LiveWebSocketHandler liveWebSocketHandler) {

        this.chatMessageRepository = chatMessageRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.liveWebSocketHandler = liveWebSocketHandler;
    }

    @Transactional
    public Map<String, Object> sendMessage(Long matchId, String text) {

        if (text == null || text.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }

        String messageText = text.trim();

        if (messageText.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message cannot exceed 500 characters");
        }

        User user = getLoggedInUser();

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        if (isAbusive(messageText)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message rejected by content moderation");
        }

        checkRateLimit(user.getId());

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setMatch(match);
        chatMessage.setUser(user);
        chatMessage.setMessage(messageText);
        chatMessage.setModerationStatus("APPROVED");

        ChatMessage saved = chatMessageRepository.save(chatMessage);

        Map<String, Object> response = new HashMap<>();
        response.put("id", saved.getId());
        response.put("matchId", matchId);
        response.put("name", user.getName());
        response.put("message", saved.getMessage());
        response.put("moderationStatus", saved.getModerationStatus());
        response.put("createdAt", saved.getCreatedAt());

        liveWebSocketHandler.broadcastChat("demo", response);

        return response;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMessages(Long matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        return chatMessageRepository
                .findByMatchAndModerationStatusOrderByCreatedAtAsc(
                        match, "APPROVED")
                .stream()
                .map(message -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", message.getId());
                    item.put("name", message.getUser().getName());
                    item.put("message", message.getMessage());
                    item.put("createdAt", message.getCreatedAt());
                    return item;
                })
                .toList();
    }

    private User getLoggedInUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal().equals("anonymousUser")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Please login");
        }

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private synchronized void checkRateLimit(Long userId) {

        LocalDateTime now = LocalDateTime.now();

        Deque<LocalDateTime> timestamps =
                messageTimestamps.computeIfAbsent(
                        userId, key -> new ArrayDeque<>());

        while (!timestamps.isEmpty()
                && !timestamps.peekFirst().isAfter(
                        now.minusSeconds(WINDOW_SECONDS))) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= MAX_MESSAGES) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Maximum 5 messages allowed in 10 seconds");
        }

        timestamps.addLast(now);
    }

    private boolean isAbusive(String text) {

        String normalized = text.toLowerCase(Locale.ROOT);

        String compact = NON_LETTERS.matcher(normalized).replaceAll("");

        for (String word : BLOCKED_WORDS) {

            if (Pattern.compile(
                    "(?<![a-z])" + Pattern.quote(word) + "(?![a-z])")
                    .matcher(normalized).find()) {
                return true;
            }

            if (compact.contains(word)) {
                return true;
            }
        }

        return false;
    }
}
