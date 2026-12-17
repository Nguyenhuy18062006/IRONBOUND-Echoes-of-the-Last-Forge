package gearsmith.server;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RunRepository {
    private final JdbcClient db;

    RunRepository(JdbcClient db) {
        this.db = db;
    }

    void insert(RunResult result) {
        db.sql("""
            INSERT INTO game_run (id, won, gold, wave, duration_ms)
            VALUES (:id, :won, :gold, :wave, :duration)
            """)
            .param("id", result.id().toString())
            .param("won", result.won())
            .param("gold", result.gold())
            .param("wave", result.wave())
            .param("duration", result.durationMs())
            .update();
    }

    Optional<RunResult> find(UUID id) {
        return db.sql("SELECT id, won, gold, wave, duration_ms FROM game_run WHERE id = :id")
            .param("id", id.toString())
            .query((row, index) -> read(row))
            .optional();
    }

    List<RunResult> best() {
        return db.sql("""
            SELECT id, won, gold, wave, duration_ms
            FROM game_run
            ORDER BY won DESC, wave DESC, gold DESC, duration_ms ASC, id ASC
            LIMIT 10
            """)
            .query((row, index) -> read(row))
            .list();
    }

    private RunResult read(java.sql.ResultSet row) throws java.sql.SQLException {
        return new RunResult(UUID.fromString(row.getString("id")), row.getBoolean("won"),
            row.getInt("gold"), row.getInt("wave"), row.getInt("duration_ms"));
    }
}
