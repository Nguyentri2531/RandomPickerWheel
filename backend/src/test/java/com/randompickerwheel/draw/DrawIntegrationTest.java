package com.randompickerwheel.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Position;
import com.randompickerwheel.draw.DrawRequest.Rank;
import com.randompickerwheel.draw.DrawResult.Team;
import com.randompickerwheel.draw.TeamRevealService.Progress;
import com.randompickerwheel.draw.TeamRevealService.Selection;
import com.randompickerwheel.draw.TeamRevealService.Start;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.reveal-pin=1234")
@Testcontainers
class DrawIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Value("${local.server.port}")
    int port;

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
                .body(new DrawRequest(2, 2, players))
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
    void revealsByRankAndLeavesSurplusPlayersOutOfTheDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        assertThatThrownBy(() -> client.post()
                        .uri("/api/reveals")
                        .body(Map.of("pin", "9999"))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(401));

        var payload = client.post()
                .uri("/api/reveals")
                .body(Map.of("pin", "1234"))
                .retrieve()
                .body(String.class);
        assertThat(payload).doesNotContain("fixedTeamNumber", "Người nghỉ");
        var started = JsonMapper.builder().build().readValue(payload, Start.class);
        assertThat(started.players()).hasSize(24);
        assertThat(started.teamCount()).isEqualTo(6);
        assertThat(started.teamSize()).isEqualTo(4);
        var progress = started.progress();
        var selections = new ArrayList<Selection>();
        var teamsByRank = Map.of(
                Rank.A, List.of(1, 2, 3, 4, 5, 6),
                Rank.B, List.of(1, 2, 3, 4, 6, 6),
                Rank.C, List.of(1, 2, 3, 4, 5, 6),
                Rank.C2, List.of(1, 2, 3, 4));
        for (var rank : List.of(Rank.A, Rank.B, Rank.C, Rank.C2)) {
            for (int team : teamsByRank.get(rank)) {
                assertThat(progress.teamNumber()).isEqualTo(team);
                assertThat(progress.availableRanks()).containsExactly(rank);
                var selected = client.post()
                        .uri("/api/reveals/{id}/next", started.id())
                        .body(Map.of("rank", rank))
                        .retrieve()
                        .body(Selection.class);
                assertThat(selected.teamNumber()).isEqualTo(team);
                assertThat(selected.player().rank()).isEqualTo(rank);
                selections.add(selected);
                progress = client.post()
                        .uri("/api/reveals/{id}/confirm", started.id())
                        .body(Map.of("name", selected.player().name(), "selectionId", selected.selectionId()))
                        .retrieve()
                        .body(Progress.class);
            }
        }
        assertThat(progress.teamNumber()).isNull();
        var selectedPlayers = selections.stream().map(Selection::player).toList();
        assertThat(selectedPlayers).hasSize(22).doesNotHaveDuplicates();
        assertThat(started.players().stream().filter(player -> !selectedPlayers.contains(player)))
                .extracting(TeamRevealService.RevealPlayer::rank)
                .containsExactlyInAnyOrder(Rank.A, Rank.C);
        assertThat(selections.stream()
                        .filter(entry -> entry.teamNumber() == 1)
                        .map(entry -> entry.player().name()))
                .containsExactlyInAnyOrder("An", "Âu", "Nôm", "Trí");

        var restarted = client.post()
                .uri("/api/reveals")
                .body(Map.of("pin", "1234"))
                .retrieve()
                .body(Start.class);
        assertThat(restarted.id()).isNotEqualTo(started.id());
        assertThat(restarted.progress()).isEqualTo(started.progress());
    }

    @Test
    void cancelsASelectionWithoutConsumingItAndRejectsStaleConfirmation() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var started = client.post()
                .uri("/api/reveals")
                .body(Map.of("pin", "1234"))
                .retrieve()
                .body(Start.class);
        assertThatThrownBy(() -> client.post()
                        .uri("/api/reveals/{id}/next", started.id())
                        .body(Map.of("rank", Rank.B))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(409));
        var first = client.post()
                .uri("/api/reveals/{id}/next", started.id())
                .body(Map.of("rank", Rank.A))
                .retrieve()
                .body(Selection.class);

        assertThat(client.post()
                        .uri("/api/reveals/{id}/cancel", started.id())
                        .body(Map.of("selectionId", first.selectionId()))
                        .retrieve()
                        .body(Progress.class))
                .isEqualTo(started.progress());

        var retry = client.post()
                .uri("/api/reveals/{id}/next", started.id())
                .body(Map.of("rank", Rank.A))
                .retrieve()
                .body(Selection.class);
        assertThat(retry.player()).isEqualTo(first.player());
        assertThat(retry.selectionId()).isNotEqualTo(first.selectionId());

        client.post()
                .uri("/api/reveals/{id}/cancel", started.id())
                .body(Map.of("selectionId", first.selectionId()))
                .retrieve()
                .toBodilessEntity();
        assertThatThrownBy(() -> client.post()
                        .uri("/api/reveals/{id}/confirm", started.id())
                        .body(Map.of("name", first.player().name(), "selectionId", first.selectionId()))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(409));
        assertThat(client.post()
                        .uri("/api/reveals/{id}/confirm", started.id())
                        .body(Map.of("name", retry.player().name(), "selectionId", retry.selectionId()))
                        .retrieve()
                        .body(Progress.class))
                .isEqualTo(new Progress(2, List.of(Rank.A)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"S", "D"})
    void rejectsUnsupportedRanks(String rank) {
        assertBadRequest(Map.of(
                "teamCount", 2,
                "teamSize", 1,
                "players", List.of(Map.of("name", "An", "rank", "A"), Map.of("name", "Bảo", "rank", rank))));
    }

    @Test
    void rejectsDuplicateNamesAndDrawsWithoutEnoughRankAPlayers() {
        var duplicates = List.of(new Player("An", Rank.A, null, null), new Player(" an ", Rank.A, null, null));
        var tooFewRankA = List.of(new Player("An", Rank.A, null, null), new Player("Bảo", Rank.C2, null, null));
        assertBadRequest(new DrawRequest(2, 1, duplicates));
        assertBadRequest(new DrawRequest(2, 1, tooFewRankA));
    }

    @Test
    void rejectsWrongCapacityAndReturnsNotFoundForMissingDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var players = List.of(new Player("An", Rank.A, null, null), new Player("Bảo", Rank.C, null, null));

        assertThatThrownBy(() -> client.post()
                        .uri("/api/draws")
                        .body(new DrawRequest(2, 2, players))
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

    private void assertBadRequest(Object request) {
        RestClient client = RestClient.create("http://localhost:" + port);
        assertThatThrownBy(() ->
                        client.post().uri("/api/draws").body(request).retrieve().toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(400));
    }
}
