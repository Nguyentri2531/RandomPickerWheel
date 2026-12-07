package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class TeamRevealService {
    private static final int TEAM_COUNT = 6;
    private static final int TEAM_SIZE = 4;
    private static final Duration SESSION_TTL = Duration.ofHours(2);

    private final DrawRepository repository;
    private final TeamBalancer balancer;
    private final byte[] pin;
    private final ConcurrentHashMap<UUID, Session> sessions = new ConcurrentHashMap<>();
    private Instant retryAt = Instant.EPOCH;
    private int failedAttempts;

    TeamRevealService(DrawRepository repository, TeamBalancer balancer, @Value("${app.reveal-pin}") String pin) {
        this.repository = repository;
        this.balancer = balancer;
        this.pin = pin.getBytes(StandardCharsets.UTF_8);
    }

    Start start(String candidatePin) {
        Instant now = Instant.now();
        verifyPin(candidatePin, now);
        List<Player> roster = repository.findActivePlayers();
        if (roster.size() != TEAM_COUNT * TEAM_SIZE
                || roster.stream()
                        .anyMatch(player -> player.fixedTeamNumber() == null
                                || player.fixedTeamNumber() > TEAM_COUNT
                                || player.name().isBlank())
                || roster.stream()
                                .map(player -> player.name().strip().toLowerCase(Locale.ROOT))
                                .distinct()
                                .count()
                        != roster.size()) {
            throw invalidRoster();
        }

        List<Team> teams;
        try {
            teams = balancer.balance(roster, TEAM_COUNT, TEAM_SIZE);
        } catch (DrawProblem reason) {
            throw invalidRoster();
        }
        sessions.values().removeIf(session -> !session.expiresAt.isAfter(now));
        UUID id = UUID.randomUUID();
        var session = new Session(teams, now.plus(SESSION_TTL));
        sessions.put(id, session);
        return new Start(
                id,
                TEAM_COUNT,
                TEAM_SIZE,
                roster.stream().map(RevealPlayer::from).toList(),
                session.progress());
    }

    Selection next(UUID id, Rank rank) {
        return session(id).next(rank);
    }

    Progress confirm(UUID id, String name, UUID selectionId) {
        return session(id).confirm(name, selectionId);
    }

    Progress cancel(UUID id, UUID selectionId) {
        return session(id).cancel(selectionId);
    }

    private Session session(UUID id) {
        Session session = sessions.get(id);
        if (session == null || !session.expiresAt.isAfter(Instant.now())) {
            sessions.remove(id);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Phiên công bố đã hết. Hãy tải lại trang.");
        }
        return session;
    }

    private synchronized void verifyPin(String candidatePin, Instant now) {
        if (pin.length == 0) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chế độ công bố chưa được cấu hình.");
        }
        if (!retryAt.isAfter(now)) {
            retryAt = now.plusSeconds(60);
            failedAttempts = 0;
        }
        if (failedAttempts >= 8) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Đã thử mã nhiều lần. Hãy đợi một phút.");
        }
        if (!MessageDigest.isEqual(pin, candidatePin.getBytes(StandardCharsets.UTF_8))) {
            failedAttempts++;
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Mã công bố không đúng.");
        }
    }

    private ResponseStatusException invalidRoster() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT, "Danh sách đã lưu phải có 6 đội hợp lệ, mỗi đội đúng 4 người.");
    }

    record RevealPlayer(String name, Rank rank) {
        private static RevealPlayer from(Player player) {
            return new RevealPlayer(player.name(), player.rank());
        }
    }

    record Progress(Integer teamNumber, List<Rank> availableRanks) {}

    record Start(UUID id, int teamCount, int teamSize, List<RevealPlayer> players, Progress progress) {}

    record Selection(UUID selectionId, int teamNumber, RevealPlayer player) {}

    private static final class Session {
        private final List<Team> teams;
        private final Instant expiresAt;
        private final Map<String, UUID> confirmed = new HashMap<>();
        private int teamIndex;
        private Selection pending;

        private Session(List<Team> teams, Instant expiresAt) {
            this.teams = teams;
            this.expiresAt = expiresAt;
        }

        private List<Player> remaining() {
            return teams.get(teamIndex).players().stream()
                    .filter(player -> !confirmed.containsKey(player.name()))
                    .toList();
        }

        private Progress progress() {
            if (teamIndex == teams.size()) {
                return new Progress(null, List.of());
            }
            return new Progress(
                    teams.get(teamIndex).number(),
                    remaining().stream().map(Player::rank).distinct().sorted().toList());
        }

        private synchronized Selection next(Rank rank) {
            if (pending != null) {
                if (pending.player().rank() != rank) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Hãy xác nhận người đang công bố.");
                }
                return pending;
            }
            if (teamIndex == teams.size()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Đã công bố đủ các đội.");
            }
            Player player = remaining().stream()
                    .filter(entry -> entry.rank() == rank)
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Đội này đã đủ hạng đó."));
            pending = new Selection(UUID.randomUUID(), teams.get(teamIndex).number(), RevealPlayer.from(player));
            return pending;
        }

        private synchronized Progress confirm(String name, UUID selectionId) {
            UUID confirmedId = confirmed.get(name);
            if (confirmedId != null && (selectionId == null || confirmedId.equals(selectionId))) {
                return progress();
            }
            if (pending == null
                    || !pending.player().name().equals(name)
                    || selectionId != null && !pending.selectionId().equals(selectionId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Người này chưa được công bố.");
            }
            confirmed.put(name, pending.selectionId());
            pending = null;
            if (remaining().isEmpty()) {
                teamIndex++;
            }
            return progress();
        }

        private synchronized Progress cancel(UUID selectionId) {
            if (confirmed.containsValue(selectionId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Lượt này đã được xác nhận.");
            }
            if (pending != null && pending.selectionId().equals(selectionId)) {
                pending = null;
            }
            return progress();
        }
    }
}
