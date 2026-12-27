
package com.krikbuzz.krikbuzz_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.BallRepository;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;

@Service
public class BallService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    public BallService(
            BallRepository ballRepository,
            MatchRepository matchRepository) {
        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
    }

    public List<Ball> getBalls(Long matchId, long since) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        return ballRepository
                .findByMatchAndSeqGreaterThanOrderBySeqAsc(match, since);
    }

    @Transactional
    public Ball addBall(Long matchId, Ball ball) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new IllegalArgumentException("Match not found"));

        long nextSeq = ballRepository.findTopByMatchOrderBySeqDesc(match)
                .map(existing -> existing.getSeq() + 1)
                .orElse(1L);

        ball.setMatch(match);
        ball.setSeq(nextSeq);

        return ballRepository.save(ball);
    }
}
