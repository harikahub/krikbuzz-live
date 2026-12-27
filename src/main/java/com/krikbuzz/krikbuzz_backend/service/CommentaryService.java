
package com.krikbuzz.krikbuzz_backend.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;

@Service
public class CommentaryService {

    private final BallRepository ballRepository;

    public CommentaryService(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    @Async
    @Transactional
    public void generateCommentary(
            Long ballId,
            int runs,
            int extras,
            boolean wicket,
            int overNumber,
            int ballNumber) {

        Ball ball = ballRepository.findById(ballId).orElse(null);

        if (ball == null) {
            return;
        }

        String commentary;

        if (wicket) {
            commentary = "OUT! A wicket falls in over "
                    + (overNumber + 1) + ".";
        } else if (runs == 6) {
            commentary = "SIX! A massive hit over the boundary!";
        } else if (runs == 4) {
            commentary = "FOUR! Beautiful boundary shot!";
        } else if (runs == 0 && extras == 0) {
            commentary = "Dot ball. The bowler keeps the batter quiet.";
        } else if (extras > 0) {
            commentary = extras + " extra run(s) added to the score.";
        } else {
            commentary = runs + " run(s) taken by the batting side.";
        }

        commentary += " Over " + (overNumber + 1)
                + ", ball " + ballNumber + ".";

        ball.setCommentary(commentary);

        ballRepository.save(ball);
    }
}
