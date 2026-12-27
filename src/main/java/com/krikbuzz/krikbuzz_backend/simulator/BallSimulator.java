
package com.krikbuzz.krikbuzz_backend.simulator;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;
import com.krikbuzz.krikbuzz_backend.service.CommentaryService;
import com.krikbuzz.krikbuzz_backend.service.PredictionService;
import com.krikbuzz.krikbuzz_backend.websocket.LiveWebSocketHandler;

@Component
@EnableScheduling
public class BallSimulator {

    private static final Logger logger =
            LoggerFactory.getLogger(BallSimulator.class);

    private static final long MAX_LEGAL_BALLS = 120;
    private static final long MAX_WICKETS = 10;

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final LiveWebSocketHandler liveWebSocketHandler;
    private final PredictionService predictionService;
    private final CommentaryService commentaryService;

    public BallSimulator(
            BallRepository ballRepository,
            MatchRepository matchRepository,
            LiveWebSocketHandler liveWebSocketHandler,
            PredictionService predictionService,
            CommentaryService commentaryService) {

        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.liveWebSocketHandler = liveWebSocketHandler;
        this.predictionService = predictionService;
        this.commentaryService = commentaryService;
    }

    @Scheduled(fixedRate = 3000)
    public void simulateBallAutomatically() {
        try {
            simulateBall(1L);
        } catch (Exception exception) {
            logger.error("Automatic ball simulation failed", exception);
        }
    }

    public Ball simulateBall(Long matchId) {

        String websocketMatchId = "demo";

        synchronized (liveWebSocketHandler.lockFor(websocketMatchId)) {

            Match match = matchRepository.findById(matchId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Match not found"));

            if (!matchId.equals(1L)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Simulator currently supports demo match ID 1 only");
            }

            Optional<Ball> lastBall =
                    ballRepository.findTopByMatchOrderBySeqDesc(match);

            long nextSeq =
                    lastBall.map(ball -> ball.getSeq() + 1).orElse(1L);

            long wickets =
                    ballRepository.countByMatchAndWicketTrue(match);

            if (nextSeq > MAX_LEGAL_BALLS || wickets >= MAX_WICKETS) {

                logger.info(
                        "Innings completed. Legal balls: {}, wickets: {}",
                        nextSeq - 1, wickets);

                return null;
            }

            Ball ball = new Ball();

            ball.setMatch(match);
            ball.setSeq(nextSeq);
            ball.setInnings(1);
            ball.setOverNumber((int) ((nextSeq - 1) / 6));
            ball.setBallNumber((int) (((nextSeq - 1) % 6) + 1));

            int[] possibleRuns = {0, 1, 2, 4, 6};

            int runs = possibleRuns[
                    (int) (nextSeq % possibleRuns.length)];

            ball.setRuns(runs);
            ball.setExtras(0);
            ball.setWicket(nextSeq % 13 == 0);
            ball.setLegalDelivery(true);

            Ball savedBall = ballRepository.save(ball);

            if (savedBall.isLegalDelivery()
                    && savedBall.getBallNumber() == 6) {

                predictionService.scoreCompletedOver(
                        match,
                        savedBall.getInnings(),
                        savedBall.getOverNumber());
            }

            liveWebSocketHandler.broadcastLocked(
                    websocketMatchId, savedBall);

            commentaryService.generateCommentary(
                    savedBall.getId(),
                    savedBall.getRuns(),
                    savedBall.getExtras(),
                    savedBall.isWicket(),
                    savedBall.getOverNumber(),
                    savedBall.getBallNumber());

            logger.info(
                    "Ball saved and broadcast: seq={}, runs={}",
                    savedBall.getSeq(),
                    savedBall.getRuns());

            return savedBall;
        }
    }
}
