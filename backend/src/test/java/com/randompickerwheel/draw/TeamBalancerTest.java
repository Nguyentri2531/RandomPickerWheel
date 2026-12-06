package com.randompickerwheel.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
        var ranks = List.of(Rank.A, Rank.B, Rank.C2, Rank.C);
        List<Player> players = IntStream.range(0, 16)
                .mapToObj(index -> player("Người " + index, ranks.get(index % ranks.size())))
                .toList();

        List<Team> teams = balancer.balance(players, 4, 4);

        assertThat(teams).hasSize(4).allSatisfy(team -> {
            assertThat(team.players()).hasSize(4).anyMatch(player -> player.rank() == Rank.A);
            assertThat(team.score()).isEqualTo(12);
        });
        assertThat(teams).flatExtracting(Team::players).containsExactlyInAnyOrderElementsOf(players);
    }

    @Test
    void findsTheSmallestGapWhileKeepingFixedPlayersInTheirTeams() {
        var players = List.of(
                new Player("An", Rank.A, null, 2),
                new Player("Bảo", Rank.B, null, 2),
                player("Chi", Rank.A),
                player("Dũng", Rank.C2),
                player("Giang", Rank.C),
                player("Hà", Rank.C));

        List<Team> teams = balancer.balance(players, 2, 3);

        assertThat(teams).extracting(Team::score).containsExactly(9, 9);
        assertThat(teams.get(1).players()).contains(players.get(0), players.get(1));
    }

    @Test
    void permitsWiderGapWhenTheFixedCompositionPreventsAnEqualSplit() {
        var players = List.of(
                new Player("An", Rank.A, null, 1),
                new Player("Bảo", Rank.A, null, 1),
                player("Chi", Rank.A),
                player("Dũng", Rank.C));

        assertThat(balancer.balance(players, 2, 2)).extracting(Team::score).containsExactly(8, 6);
    }

    @Test
    void rejectsAFeasibleAverageWhenOneFixedTeamExceedsTheLimit() {
        var players = List.of(
                new Player("An", Rank.A, null, 1),
                new Player("Bảo", Rank.A, null, 1),
                new Player("Chi", Rank.B, null, 1),
                new Player("Dũng", Rank.C, null, 1),
                player("Giang", Rank.A),
                player("Hà", Rank.C),
                player("Hiếu", Rank.C),
                player("Khánh", Rank.C));

        assertThatThrownBy(() -> balancer.balance(players, 2, 4)).isInstanceOf(DrawProblem.class);
    }

    private Player player(String name, Rank rank) {
        return new Player(name, rank, null, null);
    }
}
