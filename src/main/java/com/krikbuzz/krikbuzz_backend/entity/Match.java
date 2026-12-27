
package com.krikbuzz.krikbuzz_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String teamA;

    @Column(nullable = false)
    private String teamB;

    @Column(nullable = false)
    private String status = "LIVE";

    private int teamARuns = 0;

    private int teamAWickets = 0;

    private int teamABalls = 0;

    private int teamBRuns = 0;

    private int teamBWickets = 0;

    private int teamBBalls = 0;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Match() {
    }

    public Long getId() {
        return id;
    }

    public String getTeamA() {
        return teamA;
    }

    public void setTeamA(String teamA) {
        this.teamA = teamA;
    }

    public String getTeamB() {
        return teamB;
    }

    public void setTeamB(String teamB) {
        this.teamB = teamB;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getTeamARuns() {
        return teamARuns;
    }

    public void setTeamARuns(int teamARuns) {
        this.teamARuns = teamARuns;
    }

    public int getTeamAWickets() {
        return teamAWickets;
    }

    public void setTeamAWickets(int teamAWickets) {
        this.teamAWickets = teamAWickets;
    }

    public int getTeamABalls() {
        return teamABalls;
    }

    public void setTeamABalls(int teamABalls) {
        this.teamABalls = teamABalls;
    }

    public int getTeamBRuns() {
        return teamBRuns;
    }

    public void setTeamBRuns(int teamBRuns) {
        this.teamBRuns = teamBRuns;
    }

    public int getTeamBWickets() {
        return teamBWickets;
    }

    public void setTeamBWickets(int teamBWickets) {
        this.teamBWickets = teamBWickets;
    }

    public int getTeamBBalls() {
        return teamBBalls;
    }

    public void setTeamBBalls(int teamBBalls) {
        this.teamBBalls = teamBBalls;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
