
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.service.BallService;

@RestController
@RequestMapping("/api/matches/{matchId}/balls")
public class BallController {

    private final BallService ballService;

    public BallController(BallService ballService) {
        this.ballService = ballService;
    }

    @GetMapping
    public Map<String, Object> getBalls(
            @PathVariable Long matchId,
            @RequestParam(defaultValue = "0") long since) {

        List<Ball> balls = ballService.getBalls(matchId, since);

        return Map.of("balls", balls);
    }
}
