package com.randompickerwheel.draw;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record DrawRequest(
        @Min(2) @Max(16) int teamCount,
        @Min(1) @Max(16) int teamSize,
        @Size(min = 2, max = 32) List<@NotNull @Valid Player> players,
        boolean useActivePlayers) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Player(
            @NotBlank @Size(max = 80) String name,
            @NotNull Rank rank,
            Position position,
            @Min(1) Integer fixedTeamNumber) {}

    public enum Position {
        SETTER,
        OTHER
    }

    public enum Rank {
        A(4),
        B(3),
        C2(3),
        C(2),
        // Retained for saved results created before the current ranking rules.
        S(5),
        D(1);

        private final int points;

        Rank(int points) {
            this.points = points;
        }

        public int points() {
            return points;
        }
    }
}
