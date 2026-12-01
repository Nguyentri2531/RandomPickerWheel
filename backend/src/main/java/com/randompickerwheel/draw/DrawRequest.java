package com.randompickerwheel.draw;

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
        @NotNull @Size(min = 2, max = 32) List<@NotNull @Valid Player> players) {

    public record Player(
            @NotBlank @Size(max = 80) String name, @NotNull Rank rank) {}

    public enum Rank {
        D(1),
        C(2),
        B(3),
        A(4),
        S(5);

        private final int points;

        Rank(int points) {
            this.points = points;
        }

        public int points() {
            return points;
        }
    }
}
