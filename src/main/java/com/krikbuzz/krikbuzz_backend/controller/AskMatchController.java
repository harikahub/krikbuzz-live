
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.*;

import com.krikbuzz.krikbuzz_backend.service.AskMatchService;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
public class AskMatchController {

    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping
    public Map<String, Object> askQuestion(
            @PathVariable Long matchId,
            @RequestBody Map<String, String> request) {

        return askMatchService.askQuestion(
                matchId,
                request.get("question"));
    }
}
