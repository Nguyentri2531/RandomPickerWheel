package com.randompickerwheel.draw;

import static org.assertj.core.api.Assertions.assertThat;

import com.randompickerwheel.draw.DrawRequest.Player;
import com.randompickerwheel.draw.DrawRequest.Rank;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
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

    @Test
    void createsAndReopensASavedDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var players = List.of(
                new Player("An", Rank.S),
                new Player("Bảo", Rank.C),
                new Player("Chi", Rank.A),
                new Player("Dũng", Rank.B));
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
    }

    @Test
    void rejectsWrongCapacityAndReturnsNotFoundForMissingDraw() {
        RestClient client = RestClient.create("http://localhost:" + port);
        var players = List.of(new Player("An", Rank.S), new Player("Bảo", Rank.C));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.post()
                        .uri("/api/draws")
                        .body(new DrawRequest(2, 2, players))
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(400));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.get()
                        .uri("/api/draws/{id}", UUID.randomUUID())
                        .retrieve()
                        .toBodilessEntity())
                .isInstanceOfSatisfying(
                        RestClientResponseException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(404));
    }
}
