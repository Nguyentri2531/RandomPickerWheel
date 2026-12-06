package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Position;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class DrawService {
    private final TeamBalancer balancer;
    private final DrawRepository repository;

    DrawService(TeamBalancer balancer, DrawRepository repository) {
        this.balancer = balancer;
        this.repository = repository;
    }

    DrawResult create(DrawRequest request) {
        boolean hasManualPlayers = request.players() != null;
        if (request.useActivePlayers() == hasManualPlayers) {
            throw invalidInput("Chọn một nguồn danh sách người chơi.");
        }
        List<Player> players = request.useActivePlayers() ? activePlayers() : request.players();
        int capacity = request.teamCount() * request.teamSize();
        if (capacity > 32 || players.size() != capacity) {
            throw invalidInput("Có %d người đăng ký, cần %d người theo cấu hình hiện tại, tối đa 32 người."
                    .formatted(players.size(), capacity));
        }
        var teams = balancer.balance(normalize(players, request.teamCount()), request.teamCount(), request.teamSize());
        var score = Comparator.comparingInt(Team::score);
        int gap = teams.stream().max(score).orElseThrow().score()
                - teams.stream().min(score).orElseThrow().score();
        var result = new DrawResult(UUID.randomUUID(), Instant.now(), gap, teams);
        repository.save(result);
        return result;
    }

    List<Player> activePlayers() {
        return repository.findActivePlayers();
    }

    private List<Player> normalize(List<Player> players, int teamCount) {
        var names = new HashSet<String>();
        var normalized = new ArrayList<Player>();
        for (Player player : players) {
            String name = player.name().strip();
            if (name.isEmpty()) {
                throw invalidInput("Tên người chơi không được để trống.");
            }
            if (!names.add(name.toLowerCase(Locale.ROOT))) {
                throw invalidInput("Tên người chơi bị trùng: " + name);
            }
            if (player.rank() == Rank.S || player.rank() == Rank.D) {
                throw invalidInput("Hạng người chơi phải là A, B, C2 hoặc C.");
            }
            if (player.rank() == Rank.C2 && player.position() == Position.OTHER) {
                throw invalidInput("Hạng C2 dành cho người chơi ở vị trí chuyền hai.");
            }
            Integer fixedTeam = player.fixedTeamNumber();
            if (fixedTeam != null && (fixedTeam < 1 || fixedTeam > teamCount)) {
                throw invalidInput("Đội chỉ định của %s phải nằm trong khoảng từ 1 đến %d.".formatted(name, teamCount));
            }
            boolean setter = player.rank() == Rank.C2 || player.position() == Position.SETTER;
            normalized.add(new Player(
                    name, setter ? Rank.C2 : player.rank(), setter ? Position.SETTER : player.position(), fixedTeam));
        }
        return normalized;
    }

    private DrawProblem invalidInput(String message) {
        return new DrawProblem(DrawProblem.Code.INVALID_INPUT, message);
    }

    DrawResult find(UUID id) {
        return repository
                .find(id)
                .orElseThrow(() -> new DrawProblem(DrawProblem.Code.NOT_FOUND, "Không tìm thấy kết quả chia đội."));
    }
}
