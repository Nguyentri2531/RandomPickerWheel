package com.randompickerwheel.draw;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
class DrawRepository {
    private final JdbcClient jdbc;
    private final JsonMapper json;

    DrawRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void save(DrawResult result) {
        jdbc.sql("INSERT INTO draws (id, result) VALUES (:id, CAST(:result AS jsonb))")
                .param("id", result.id())
                .param("result", json.writeValueAsString(result))
                .update();
    }

    Optional<DrawResult> find(UUID id) {
        return jdbc.sql("SELECT result::text FROM draws WHERE id = :id")
                .param("id", id)
                .query((row, index) -> json.readValue(row.getString(1), DrawResult.class))
                .optional();
    }
}
