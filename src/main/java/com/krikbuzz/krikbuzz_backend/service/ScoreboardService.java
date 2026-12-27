
package com.krikbuzz.krikbuzz_backend.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;

@Service
public class ScoreboardService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    public ScoreboardService(
            BallRepository ballRepository,
            MatchRepository matchRepository) {
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
    }

    public Map<String, Object> getScore(Long matchId, int innings) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        List<Ball> balls =
                ballRepository.findByMatchAndSeqGreaterThanOrderBySeqAsc(
                        match, 0L);

        int totalRuns = 0;
        int wickets = 0;
        int legalBalls = 0;

        for (Ball ball : balls) {

            if (ball.getInnings() != innings) {
                continue;
            }

            totalRuns += ball.getRuns() + ball.getExtras();

            if (ball.isWicket()) {
                wickets++;
            }

            if (ball.isLegalDelivery()) {
                legalBalls++;
            }
        }

        double runRate = legalBalls == 0
                ? 0.0
                : (totalRuns * 6.0) / legalBalls;

        String overs = (legalBalls / 6) + "." + (legalBalls % 6);

        Map<String, Object> score = new HashMap<>();
        score.put("matchId", matchId);
        score.put("innings", innings);
        score.put("team", innings == 1
                ? match.getTeamA() : match.getTeamB());
        score.put("runs", totalRuns);
        score.put("wickets", wickets);
        score.put("legalBalls", legalBalls);
        score.put("overs", overs);
        score.put("runRate", Math.round(runRate * 100.0) / 100.0);

        return score;
    }
}
