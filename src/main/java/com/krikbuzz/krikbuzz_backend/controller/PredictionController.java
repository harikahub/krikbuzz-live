
package com.krikbuzz.krikbuzz_backend.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.krikbuzz.krikbuzz_backend.service.PredictionService;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    public static class PredictionRequest {

        @Min(1)
        @Max(2)
        private int innings;

        @Min(0)
        private int over;

        @NotBlank
        private String bucket;

        public int getInnings() {
            return innings;
        }

        public void setInnings(int innings) {
            this.innings = innings;
        }

        public int getOver() {
            return over;
        }

        public void setOver(int over) {
            this.over = over;
        }

        public String getBucket() {
            return bucket;
        }

        public void setBucket(String bucket) {
            this.bucket = bucket;
        }
    }

    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitPrediction(
            @PathVariable Long matchId,
            @Valid @RequestBody PredictionRequest request) {

        return predictionService.submitPrediction(
                matchId,
                request.getInnings(),
                request.getOver(),
                request.getBucket());
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> getLeaderboard(
            @PathVariable Long matchId) {

        return predictionService.getLeaderboard(matchId);
    }
}
