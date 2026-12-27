
package com.krikbuzz.krikbuzz_backend.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;

@Service
public class AskMatchService {

    private final ScoreboardService scoreboardService;
    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    public AskMatchService(
            ScoreboardService scoreboardService,
            BallRepository ballRepository,
            MatchRepository matchRepository) {

        this.scoreboardService = scoreboardService;
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
    }

    public Map<String, Object> askQuestion(
            Long matchId, String question) {

        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty");
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        String q = question.toLowerCase(Locale.ROOT).trim();

        int innings = q.contains("second innings")
                || q.contains("innings 2")
                || q.contains("innings two") ? 2 : 1;

        Map<String, Object> answer = new HashMap<>();
        answer.put("question", question);
        answer.put("answer", findAnswer(match, matchId, innings, q));

        return answer;
    }

    private String findAnswer(
            Match match, Long matchId, int innings, String question) {

        Map<String, Object> score =
                scoreboardService.getScore(matchId, innings);

        int runs = (int) score.get("runs");
        int wickets = (int) score.get("wickets");
        String overs = (String) score.get("overs");
        double runRate = ((Number) score.get("runRate")).doubleValue();

        if (question.contains("last over")) {
            return getLastOverAnswer(match, innings);
        }

        if (question.contains("run rate")
                || question.contains("scoring rate")) {

            return "The current run rate is " + runRate + ".";
        }

        if (question.contains("wicket")
                || question.contains("out")) {

            return "The team has lost " + wickets + " wicket(s).";
        }

        if (question.contains("over")
                || question.contains("overs")) {

            return "The team has completed " + overs + " overs.";
        }

        if (question.contains("score")
                || question.contains("runs")
                || question.contains("total")) {

            String team = innings == 1
                    ? match.getTeamA() : match.getTeamB();

            return team + " have scored "
                    + runs + "/" + wickets
                    + " in " + overs + " overs.";
        }

        if (question.contains("commentary")) {
            return getLatestCommentary(match, innings);
        }

        return "Sorry, I cannot answer that question because the required information is not available in the stored match data.";
    }

    private String getLastOverAnswer(Match match, int innings) {

        List<Ball> balls =
                ballRepository.findByMatchAndSeqGreaterThanOrderBySeqAsc(
                        match, 0L);

        int latestOver = -1;

        for (Ball ball : balls) {
            if (ball.getInnings() == innings) {
                latestOver = Math.max(
                        latestOver, ball.getOverNumber());
            }
        }

        if (latestOver == -1) {
            return "No ball data is available for this innings.";
        }

        List<Ball> overBalls =
                ballRepository.findByMatchAndInningsAndOverNumberOrderBySeqAsc(
                        match, innings, latestOver);

        int overRuns = 0;
        int overWickets = 0;

        for (Ball ball : overBalls) {
            overRuns += ball.getRuns() + ball.getExtras();

            if (ball.isWicket()) {
                overWickets++;
            }
        }

        return "Over " + (latestOver + 1)
                + " has " + overRuns + " run(s) and "
                + overWickets + " wicket(s).";
    }

    private String getLatestCommentary(Match match, int innings) {

        List<Ball> balls =
                ballRepository.findByMatchAndSeqGreaterThanOrderBySeqAsc(
                        match, 0L);

        for (int i = balls.size() - 1; i >= 0; i--) {

            Ball ball = balls.get(i);

            if (ball.getInnings() == innings
                    && ball.getCommentary() != null
                    && !ball.getCommentary().isBlank()) {

                return ball.getCommentary();
            }
        }

        return "No commentary is available yet.";
    }
}
