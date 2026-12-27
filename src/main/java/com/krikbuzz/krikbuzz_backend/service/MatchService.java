
package com.krikbuzz.krikbuzz_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krikbuzz.krikbuzz_backend.entity.Match;
import com.krikbuzz.krikbuzz_backend.repository.MatchRepository;

@Service
public class MatchService {

    private final MatchRepository matchRepository;

    public MatchService(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    public Match getMatch(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Match not found"));
    }

    @Transactional
    public Match createDemoMatch() {

        return matchRepository.findById(1L).orElseGet(() -> {

            Match match = new Match();

            match.setTeamA("India");
            match.setTeamB("Australia");
            match.setStatus("LIVE");

            return matchRepository.save(match);
        });
    }
}
