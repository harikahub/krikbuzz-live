
package com.krikbuzz.krikbuzz_backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.krikbuzz.krikbuzz_backend.service.MatchService;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeDemoMatch(MatchService matchService) {
        return args -> matchService.createDemoMatch();
    }
}
