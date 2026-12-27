
package com.krikbuzz.krikbuzz_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;

public interface BallRepository extends JpaRepository<Ball, Long> {

    List<Ball> findByMatchAndSeqGreaterThanOrderBySeqAsc(
            Match match, long seq);

    Optional<Ball> findTopByMatchOrderBySeqDesc(Match match);

    List<Ball> findByMatchAndInningsAndOverNumberOrderBySeqAsc(
            Match match, int innings, int overNumber);

    boolean existsByMatchAndSeq(Match match, long seq);
}
