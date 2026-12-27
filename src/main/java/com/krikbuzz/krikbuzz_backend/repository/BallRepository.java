
package com.krikbuzz.krikbuzz_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.krikbuzz.krikbuzz_backend.entity.Ball;
import com.krikbuzz.krikbuzz_backend.entity.Match;

@Repository
public interface BallRepository extends JpaRepository<Ball, Long> {

    Optional<Ball> findTopByMatchOrderBySeqDesc(Match match);

    List<Ball> findByMatchAndSeqGreaterThanOrderBySeqAsc(
            Match match, Long seq);

    List<Ball> findByMatchAndInningsOrderBySeqAsc(
            Match match, Integer innings);

    List<Ball> findByMatchAndInningsAndOverNumberOrderBySeqAsc(
            Match match, Integer innings, Integer overNumber);

    long countByMatchAndWicketTrue(Match match);
}
