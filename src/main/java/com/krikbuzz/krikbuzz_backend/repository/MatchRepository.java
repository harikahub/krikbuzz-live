
package com.krikbuzz.krikbuzz_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.krikbuzz.krikbuzz_backend.entity.Match;

public interface MatchRepository extends JpaRepository<Match, Long> {
}
