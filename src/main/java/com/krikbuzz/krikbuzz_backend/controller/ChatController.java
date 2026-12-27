
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.krikbuzz.krikbuzz_backend.service.ChatService;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> sendMessage(
            @PathVariable Long matchId,
            @RequestBody Map<String, String> request) {

        return chatService.sendMessage(
                matchId,
                request.get("text")
        );
    }

    @GetMapping
    public List<Map<String, Object>> getMessages(
            @PathVariable Long matchId) {

        return chatService.getMessages(matchId);
    }
}
