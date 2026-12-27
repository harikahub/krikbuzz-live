
package com.krikbuzz.krikbuzz_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.krikbuzz_backend.entity.Prediction;
import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.entity.User;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    Optional<Prediction> findByUserAndMatchAndInningsAndOver(
            User user, Match match, int innings, int over);

    List<Prediction> findByMatchOrderByPointsDesc(Match match);

    List<Prediction> findByMatchAndInningsAndOver(
            Match match, int innings, int over);
}
