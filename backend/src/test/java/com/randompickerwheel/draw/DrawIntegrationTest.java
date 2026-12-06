package com.randompickerwheel.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Position;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DrawIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Value("${local.server.port}")
    int port;

    @Autowired
    DrawRepository repository;

    @Test
    void createsAndReopensASavedDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var players = List.of(
                new Player("An", Rank.A, null, null),
                new Player("Bảo", Rank.C, Position.SETTER, null),
                new Player("Chi", Rank.A, null, null),
                new Player("Dũng", Rank.B, null, null));
        var created = client.post()
                .uri("/api/draws")
                .body(new DrawRequest(2, 2, players, false))
                .retrieve()
                .toEntity(DrawResult.class);

        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).isNotNull();
        var reopened = client.get()
                .uri("/api/draws/{id}", created.getBody().id())
                .retrieve()
                .body(DrawResult.class);
        assertThat(reopened).isEqualTo(created.getBody());
        assertThat(reopened.scoreGap()).isZero();
        assertThat(reopened.teams())
                .flatExtracting(Team::players)
                .contains(new Player("Bảo", Rank.C2, Position.SETTER, null));
    }

    @Test
    @Sql(statements = "INSERT INTO players (name, rank, is_active) VALUES ('Người nghỉ', 'A', FALSE)")
    @Sql(
            statements = "DELETE FROM players WHERE name = 'Người nghỉ'",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void drawsTheActiveRosterAndHonorsFixedTeams() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var roster = client.get().uri("/api/draws/active-players").retrieve().body(Player[].class);
        assertThat(roster).hasSize(24);

        var result = client.post()
                .uri("/api/draws")
                .body(new DrawRequest(6, 4, null, true))
                .retrieve()
                .body(DrawResult.class);

        assertThat(result.scoreGap()).isZero();
        assertThat(result.teams()).hasSize(6).allSatisfy(team -> {
            assertThat(team.score()).isEqualTo(12);
            assertThat(team.players()).hasSize(4).anyMatch(player -> player.rank() == Rank.A);
            assertThat(team.players())
                    .filteredOn(player -> player.fixedTeamNumber() != null)
                    .allSatisfy(player -> assertThat(player.fixedTeamNumber()).isEqualTo(team.number()));
        });
        assertThat(result.teams()).flatExtracting(Team::players).containsExactlyInAnyOrder(roster);
    }

    @Test
    void reopensResultsWithLegacyRanks() {
        var result = new DrawResult(
                UUID.randomUUID(),
                Instant.now(),
                4,
                List.of(
                        new Team(1, 5, List.of(new Player("An", Rank.S, null, null))),
                        new Team(2, 1, List.of(new Player("Bảo", Rank.D, null, null)))));
        repository.save(result);

        assertThat(RestClient.create("http://localhost:" + port)
                        .get()
                        .uri("/api/draws/{id}", result.id())
                        .retrieve()
                        .body(DrawResult.class))
                .isEqualTo(result);
    }

    @Test
    void rejectsDuplicateNamesLegacyRanksAndDrawsWithoutEnoughRankAPlayers() {
        assertBadRequest(List.of(new Player("An", Rank.A, null, null), new Player(" an ", Rank.A, null, null)));
        assertBadRequest(List.of(new Player("An", Rank.A, null, null), new Player("Bảo", Rank.S, null, null)));
        assertBadRequest(List.of(new Player("An", Rank.A, null, null), new Player("Bảo", Rank.C2, null, null)));
    }

    @Test
    void rejectsWrongCapacityAndReturnsNotFoundForMissingDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var players = List.of(new Player("An", Rank.A, null, null), new Player("Bảo", Rank.C, null, null));

        assertThatThrownBy(() -> client.post()
                        .uri("/api/draws")
                        .body(new DrawRequest(2, 2, players, false))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(400));
        assertThatThrownBy(() -> client.get()
                        .uri("/api/draws/{id}", UUID.randomUUID())
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(404));
    }

    private void assertBadRequest(List<Player> players) {
        RestClient client = RestClient.create("http://localhost:" + port);
        assertThatThrownBy(() -> client.post()
                        .uri("/api/draws")
                        .body(new DrawRequest(2, 1, players, false))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(400));
    }
}
