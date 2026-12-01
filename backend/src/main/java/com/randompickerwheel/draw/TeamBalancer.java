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
    List<Team> balance(DrawRequest request) {
        List<List<Player>> byRank = new ArrayList<>();
        int[] counts = new int[Rank.values().length];
        for (Rank rank : Rank.values()) {
            List<Player> players = new ArrayList<>(request.players().stream()
                    .filter(player -> player.rank() == rank)
                    .map(player -> new Player(player.name().strip(), rank))
                    .toList());
            Collections.shuffle(players);
            counts[rank.ordinal()] = players.size();
            byRank.add(players);
        }

        List<Composition> candidates = new ArrayList<>();
        generate(counts, new int[counts.length], 0, request.teamSize(), 0, candidates);
        Collections.shuffle(candidates);
        int total = request.players().stream()
                .mapToInt(player -> player.rank().points())
                .sum();
        List<Composition> selected = optimal(candidates, counts, total, request.teamCount(), request.teamSize());
        Collections.shuffle(selected);
        List<Team> teams = new ArrayList<>();
        for (Composition composition : selected) {
            List<Player> players = new ArrayList<>();
            for (int rank = 0; rank < counts.length; rank++) {
                List<Player> pool = byRank.get(rank);
                for (int i = 0; i < composition.counts()[rank]; i++) {
                    players.add(pool.removeLast());
                }
            }
            Collections.shuffle(players);
            teams.add(new Team(teams.size() + 1, composition.score(), List.copyOf(players)));
        }
        return List.copyOf(teams);
    }

    private List<Composition> optimal(
            List<Composition> candidates, int[] available, int total, int teamCount, int teamSize) {
        int minimum = teamSize;
        int maximum = teamSize * Rank.S.points();
        int floorAverage = total / teamCount;
        int ceilingAverage = (total + teamCount - 1) / teamCount;
        // Try narrower score bands first. Every valid partition fits some band.
        for (int gap = ceilingAverage - floorAverage; gap <= maximum - minimum; gap++) {
            List<Integer> lowerBounds = new ArrayList<>();
            for (int lower = Math.max(minimum, ceilingAverage - gap);
                    lower <= Math.min(floorAverage, maximum - gap);
                    lower++) {
                lowerBounds.add(lower);
            }
            Collections.shuffle(lowerBounds);
            for (int lower : lowerBounds) {
                int upper = lower + gap;
                List<Composition> eligible = candidates.stream()
                        .filter(option -> option.score() >= lower && option.score() <= upper)
                        .toList();
                List<Composition> selected = new ArrayList<>();
                if (search(eligible, available.clone(), total, teamCount, lower, upper, new HashSet<>(), selected)) {
                    return selected;
                }
            }
        }
        throw new IllegalStateException("Không tìm được cách chia đội.");
    }

    private boolean search(
            List<Composition> eligible,
            int[] remaining,
            int score,
            int teams,
            int lower,
            int upper,
            Set<Long> visited,
            List<Composition> selected) {
        if (teams == 0) {
            return true;
        }
        if (score < teams * lower || score > teams * upper || !visited.add(stateKey(remaining))) {
            return false;
        }
        int anchor = remaining.length - 1;
        while (remaining[anchor] == 0) {
            anchor--;
        }
        // Only try a team containing the highest remaining rank. Team order does not affect feasibility.
        for (Composition option : eligible) {
            if (option.counts()[anchor] == 0 || !fits(option.counts(), remaining)) {
                continue;
            }
            for (int rank = 0; rank < remaining.length; rank++) {
                remaining[rank] -= option.counts()[rank];
            }
            selected.add(option);
            if (search(eligible, remaining, score - option.score(), teams - 1, lower, upper, visited, selected)) {
                return true;
            }
            selected.removeLast();
            for (int rank = 0; rank < remaining.length; rank++) {
                remaining[rank] += option.counts()[rank];
            }
        }
        return false;
    }

    private long stateKey(int[] counts) {
        long key = 0;
        for (int count : counts) {
            key = (key << 6) | count;
        }
        return key;
    }

    private boolean fits(int[] needed, int[] remaining) {
        for (int rank = 0; rank < needed.length; rank++) {
            if (needed[rank] > remaining[rank]) {
                return false;
            }
        }
        return true;
    }

    private void generate(int[] available, int[] counts, int rank, int slots, int score, List<Composition> candidates) {
        if (rank == counts.length) {
            if (slots == 0) {
                candidates.add(new Composition(counts.clone(), score));
            }
            return;
        }
        for (int count = 0; count <= Math.min(slots, available[rank]); count++) {
            counts[rank] = count;
            generate(available, counts, rank + 1, slots - count, score + count * (rank + 1), candidates);
        }
    }

    private record Composition(int[] counts, int score) {}
}
