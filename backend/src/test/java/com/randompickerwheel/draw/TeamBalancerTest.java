package com.randompickerwheel.draw;

import static org.assertj.core.api.Assertions.assertThat;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TeamBalancerTest {
    private final TeamBalancer balancer = new TeamBalancer();

    @Test
    void balancesSixteenPlayersWithoutLosingOrDuplicatingAnyone() {
        List<Player> players = IntStream.range(0, 16)
                .mapToObj(index -> new Player("Người " + index, Rank.values()[index % 5]))
                .toList();

        List<Team> teams = balancer.balance(new DrawRequest(4, 4, players));

        assertThat(teams).hasSize(4).allSatisfy(team -> {
            assertThat(team.players()).hasSize(4);
            assertThat(team.score())
                    .isEqualTo(team.players().stream()
                            .mapToInt(player -> player.rank().points())
                            .sum());
        });
        assertThat(teams).flatExtracting(Team::players).containsExactlyInAnyOrderElementsOf(players);
        assertThat(teams).extracting(Team::score).containsExactlyInAnyOrder(11, 12, 12, 11);
    }

    @Test
    void findsBalancedPairing() {
        var players = List.of(
                new Player("An", Rank.S),
                new Player("Bảo", Rank.C),
                new Player("Chi", Rank.A),
                new Player("Dũng", Rank.B));

        assertThat(balancer.balance(new DrawRequest(2, 2, players)))
                .extracting(Team::score)
                .containsExactly(7, 7);
    }

    @Test
    void permitsWiderGapWhenAnEqualSplitDoesNotExist() {
        var players = List.of(
                new Player("An", Rank.S),
                new Player("Bảo", Rank.D),
                new Player("Chi", Rank.D),
                new Player("Dũng", Rank.D));

        assertThat(balancer.balance(new DrawRequest(2, 2, players)))
                .extracting(Team::score)
                .containsExactlyInAnyOrder(6, 2);
    }
}
