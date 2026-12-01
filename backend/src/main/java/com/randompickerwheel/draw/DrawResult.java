package com.randompickerwheel.draw;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DrawResult(UUID id, Instant createdAt, int scoreGap, List<Team> teams) {
    public record Team(int number, int score, List<DrawRequest.Player> players) {}
}
