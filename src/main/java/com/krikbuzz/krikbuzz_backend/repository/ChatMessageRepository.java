
package com.krikbuzz.krikbuzz_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.krikbuzz_backend.entity.ChatMessage;
import com.krikbuzz.krikbuzz_backend.entity.Match;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByMatchOrderByCreatedAtAsc(Match match);

    List<ChatMessage> findByMatchAndModerationStatusOrderByCreatedAtAsc(
            Match match, String moderationStatus);
}
