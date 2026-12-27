
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.service.MatchService;
import com.krikbuzz.krikbuzz_backend.simulator.BallSimulator;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final BallSimulator ballSimulator;

    public MatchController(
            MatchService matchService,
            BallSimulator ballSimulator) {

        this.matchService = matchService;
        this.ballSimulator = ballSimulator;
    }

    @GetMapping
    public List<Match> getMatches() {
        return matchService.getAllMatches();
    }

    @PostMapping("/demo")
    public ResponseEntity<Match> createDemoMatch() {
        return ResponseEntity.ok(matchService.createDemoMatch());
    }

    @PostMapping("/{matchId}/simulate")
    public ResponseEntity<Ball> simulateBall(
            @PathVariable Long matchId) {

        Ball ball = ballSimulator.simulateBall(matchId);

        return ResponseEntity.ok(ball);
    }
}
