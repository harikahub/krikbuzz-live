
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krikbuzz.krikbuzz_backend.service.ScoreboardService;

@RestController
@RequestMapping("/api/matches")
public class ScoreboardController {

    private final ScoreboardService scoreboardService;

    public ScoreboardController(ScoreboardService scoreboardService) {
        this.scoreboardService = scoreboardService;
    }

    @GetMapping("/{matchId}/scoreboard")
    public Map<String, Object> getScoreboard(
            @PathVariable Long matchId,
            @RequestParam(defaultValue = "1") int innings) {

        return scoreboardService.getScore(matchId, innings);
    }
}
