package com.randompickerwheel.draw;

import com.randompickerwheel.draw.DrawResult.Team;
import java.time.Instant;
import java.util.Comparator;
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
        int capacity = request.teamCount() * request.teamSize();
        if (request.players().size() != capacity) {
            throw new DrawProblem(
                    DrawProblem.Code.INVALID_CAPACITY,
                    "Có %d người đăng ký, cần %d người theo cấu hình hiện tại."
                            .formatted(request.players().size(), capacity));
        }
        var teams = balancer.balance(request);
        var score = Comparator.comparingInt(Team::score);
        int gap = teams.stream().max(score).orElseThrow().score()
                - teams.stream().min(score).orElseThrow().score();
        var result = new DrawResult(UUID.randomUUID(), Instant.now(), gap, teams);
        repository.save(result);
        return result;
    }

    DrawResult find(UUID id) {
        return repository
                .find(id)
                .orElseThrow(() -> new DrawProblem(DrawProblem.Code.NOT_FOUND, "Không tìm thấy kết quả chia đội."));
    }
}
