
package com.krikbuzz.krikbuzz_backend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.entity.Prediction;
import com.krikbuzz.krikbuzz_backend.entity.User;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;
import com.krikbuzz.krikbuzz_backend.repository.PredictionRepository;
import com.krikbuzz.krikbuzz_backend.repository.UserRepository;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final BallRepository ballRepository;

    private static final List<String> BUCKETS =
            List.of("0-5", "6-10", "11+");

    public PredictionService(
            PredictionRepository predictionRepository,
            MatchRepository matchRepository,
            UserRepository userRepository,
            BallRepository ballRepository) {

        this.predictionRepository = predictionRepository;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.ballRepository = ballRepository;
    }

    private User getLoggedInUser() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));
    }

    @Transactional
    public Map<String, Object> submitPrediction(
            Long matchId, int innings, int over, String bucket) {

        if (innings < 1 || innings > 2 || over < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid innings or over");
        }

        if (!BUCKETS.contains(bucket)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bucket must be 0-5, 6-10 or 11+");
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        User user = getLoggedInUser();

        // A prediction is locked as soon as a ball in that over is stored.
        List<Ball> balls = ballRepository
                .findByMatchAndInningsAndOverNumberOrderBySeqAsc(
                        match, innings, over);

        if (!balls.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Predictions for this over are locked");
        }

        boolean alreadyPredicted = predictionRepository
                .findByUserAndMatchAndInningsAndOver(
                        user, match, innings, over)
                .isPresent();

        if (alreadyPredicted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted for this over");
        }

        Prediction prediction = new Prediction();

        prediction.setUser(user);
        prediction.setMatch(match);
        prediction.setInnings(innings);
        prediction.setOver(over);
        prediction.setBucket(bucket);
        prediction.setPoints(0);

        Prediction saved = predictionRepository.save(prediction);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Prediction submitted successfully");
        response.put("innings", saved.getInnings());
        response.put("over", saved.getOver());
        response.put("bucket", saved.getBucket());
        response.put("points", saved.getPoints());

        return response;
    }

    @Transactional
    public void scoreCompletedOver(Match match, int innings, int over) {

        List<Ball> balls = ballRepository
                .findByMatchAndInningsAndOverNumberOrderBySeqAsc(
                        match, innings, over);

        long legalBalls = balls.stream()
                .filter(Ball::isLegalDelivery)
                .count();

        // Score predictions only after six legal deliveries.
        if (legalBalls < 6) {
            return;
        }

        int totalRuns = balls.stream()
                .mapToInt(ball -> ball.getRuns() + ball.getExtras())
                .sum();

        String actualBucket = getBucket(totalRuns);

        List<Prediction> predictions =
                predictionRepository.findByMatchAndInningsAndOver(
                        match, innings, over);

        for (Prediction prediction : predictions) {

            int predictedIndex =
                    BUCKETS.indexOf(prediction.getBucket());

            int actualIndex =
                    BUCKETS.indexOf(actualBucket);

            int points;

            if (predictedIndex == actualIndex) {
                points = 10;
            } else if (Math.abs(predictedIndex - actualIndex) == 1) {
                points = 3;
            } else {
                points = 0;
            }

            prediction.setPoints(points);
            predictionRepository.save(prediction);
        }
    }

    private String getBucket(int runs) {

        if (runs <= 5) {
            return "0-5";
        }

        if (runs <= 10) {
            return "6-10";
        }

        return "11+";
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getLeaderboard(Long matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        List<Prediction> predictions =
                new ArrayList<>(
                        predictionRepository.findByMatchOrderByPointsDesc(match));

        predictions.sort(
                Comparator.comparing(
                        (Prediction p) -> p.getPoints() == null
                                ? 0 : p.getPoints())
                        .reversed());

        List<Map<String, Object>> leaderboard = new ArrayList<>();

        for (Prediction prediction : predictions) {

            Map<String, Object> row = new HashMap<>();

            row.put("name", prediction.getUser().getName());
            row.put("innings", prediction.getInnings());
            row.put("over", prediction.getOver());
            row.put("bucket", prediction.getBucket());
            row.put("points", prediction.getPoints() == null
                    ? 0 : prediction.getPoints());

            leaderboard.add(row);
        }

        return leaderboard;
    }
}
