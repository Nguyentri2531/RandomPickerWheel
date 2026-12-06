package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
class TeamBalancer {
    private static final int MAX_TEAM_SCORE = 12;
    private static final Rank[] RANKS = Rank.values();

    List<Team> balance(List<Player> players, int teamCount, int teamSize) {
        List<List<Player>> fixedTeams = new ArrayList<>();
        for (int team = 0; team < teamCount; team++) {
            fixedTeams.add(new ArrayList<>());
        }

        List<List<Player>> pools = new ArrayList<>();
        for (Rank rank : RANKS) {
            pools.add(new ArrayList<>());
        }
        int[] available = new int[RANKS.length];
        int total = 0;
        int rankACount = 0;
        for (Player player : players) {
            total += player.rank().points();
            if (player.rank() == Rank.A) {
                rankACount++;
            }
            if (player.fixedTeamNumber() == null) {
                int rank = player.rank().ordinal();
                pools.get(rank).add(player);
                available[rank]++;
            } else {
                fixedTeams.get(player.fixedTeamNumber() - 1).add(player);
            }
        }
        if (rankACount < teamCount || total > teamCount * MAX_TEAM_SCORE) {
            throw noValidDraw();
        }

        List<List<Composition>> options = new ArrayList<>();
        for (List<Player> fixed : fixedTeams) {
            int fixedScore =
                    fixed.stream().mapToInt(player -> player.rank().points()).sum();
            boolean hasRankA = fixed.stream().anyMatch(player -> player.rank() == Rank.A);
            List<Composition> candidates = new ArrayList<>();
            generate(available, new int[RANKS.length], 0, teamSize - fixed.size(), fixedScore, hasRankA, candidates);
            if (candidates.isEmpty()) {
                throw noValidDraw();
            }
            Collections.shuffle(candidates);
            options.add(candidates);
        }

        List<Composition> selected = optimal(options, available, total);
        pools.forEach(Collections::shuffle);
        List<Team> teams = new ArrayList<>();
        for (int team = 0; team < teamCount; team++) {
            Composition composition = selected.get(team);
            List<Player> members = fixedTeams.get(team);
            for (int rank = 0; rank < RANKS.length; rank++) {
                for (int i = 0; i < composition.counts()[rank]; i++) {
                    members.add(pools.get(rank).removeLast());
                }
            }
            Collections.shuffle(members);
            teams.add(new Team(team + 1, composition.score(), List.copyOf(members)));
        }
        return List.copyOf(teams);
    }

    private List<Composition> optimal(List<List<Composition>> options, int[] available, int total) {
        int teamCount = options.size();
        int floorAverage = total / teamCount;
        int ceilingAverage = (total + teamCount - 1) / teamCount;
        // The first feasible interval gives the smallest possible score gap.
        for (int gap = ceilingAverage - floorAverage; gap <= MAX_TEAM_SCORE; gap++) {
            List<Integer> lowerBounds = new ArrayList<>();
            for (int lower = Math.max(0, ceilingAverage - gap);
                    lower <= Math.min(floorAverage, MAX_TEAM_SCORE - gap);
                    lower++) {
                lowerBounds.add(lower);
            }
            Collections.shuffle(lowerBounds);
            for (int lower : lowerBounds) {
                List<Composition> selected = new ArrayList<>();
                if (search(options, available.clone(), 0, lower, lower + gap, new HashSet<>(), selected)) {
                    return selected;
                }
            }
        }
        throw noValidDraw();
    }

    private boolean search(
            List<List<Composition>> options,
            int[] remaining,
            int team,
            int lower,
            int upper,
            Set<Long> visited,
            List<Composition> selected) {
        if (team == options.size()) {
            return true;
        }
        if (!visited.add(stateKey(team, remaining))) {
            return false;
        }
        for (Composition option : options.get(team)) {
            if (option.score() < lower || option.score() > upper || !fits(option.counts(), remaining)) {
                continue;
            }
            for (int rank = 0; rank < RANKS.length; rank++) {
                remaining[rank] -= option.counts()[rank];
            }
            selected.add(option);
            if (search(options, remaining, team + 1, lower, upper, visited, selected)) {
                return true;
            }
            selected.removeLast();
            for (int rank = 0; rank < RANKS.length; rank++) {
                remaining[rank] += option.counts()[rank];
            }
        }
        return false;
    }

    private long stateKey(int team, int[] counts) {
        long key = team;
        for (int count : counts) {
            key = (key << 6) | count;
        }
        return key;
    }

    private boolean fits(int[] needed, int[] remaining) {
        for (int rank = 0; rank < RANKS.length; rank++) {
            if (needed[rank] > remaining[rank]) {
                return false;
            }
        }
        return true;
    }

    private void generate(
            int[] available,
            int[] counts,
            int rank,
            int slots,
            int score,
            boolean hasRankA,
            List<Composition> candidates) {
        if (slots < 0 || score + 2 * slots > MAX_TEAM_SCORE) {
            return;
        }
        if (rank == RANKS.length) {
            if (slots == 0 && hasRankA) {
                candidates.add(new Composition(counts.clone(), score));
            }
            return;
        }
        Rank current = RANKS[rank];
        for (int count = 0; count <= Math.min(slots, available[rank]); count++) {
            counts[rank] = count;
            generate(
                    available,
                    counts,
                    rank + 1,
                    slots - count,
                    score + count * current.points(),
                    hasRankA || current == Rank.A && count > 0,
                    candidates);
        }
    }

    private DrawProblem noValidDraw() {
        return new DrawProblem(
                DrawProblem.Code.INVALID_INPUT,
                "Không có cách chia đủ quân số để mỗi đội có ít nhất một người hạng A và tối đa 12 điểm.");
    }

    private record Composition(int[] counts, int score) {}
}
