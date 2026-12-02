package repository;

import model.Match;
import model.MatchStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class MatchRepository {
    public List<Match> list(Connection connection, MatchStatus status) throws SQLException {
        String sql = """
                SELECT * FROM matches WHERE status = ?
                ORDER BY julianday(decided_at) DESC, score DESC, found_id, lost_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            return readList(statement);
        }
    }

    public Optional<Match> find(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM matches WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows)) : Optional.empty();
            }
        }
    }

    public List<Match> pendingFor(Connection connection, long reportId) throws SQLException {
        String sql = """
                SELECT * FROM matches WHERE status = 'PENDING' AND (lost_id = ? OR found_id = ?)
                ORDER BY score DESC, found_id, lost_id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, reportId);
            statement.setLong(2, reportId);
            return readList(statement);
        }
    }

    public void saveCandidate(Connection connection, long lostId, long foundId, int score) throws SQLException {
        String sql = """
                INSERT INTO matches (lost_id, found_id, score) VALUES (?, ?, ?)
                ON CONFLICT (lost_id, found_id) DO UPDATE SET score = excluded.score
                WHERE matches.status = 'PENDING'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, lostId);
            statement.setLong(2, foundId);
            statement.setInt(3, score);
            statement.executeUpdate();
        }
    }

    public void updatePendingScore(Connection connection, long id, int score) throws SQLException {
        String sql = "UPDATE matches SET score = ? WHERE id = ? AND status = 'PENDING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, score);
            statement.setLong(2, id);
            statement.executeUpdate();
        }
    }

    public void deletePending(Connection connection, long id) throws SQLException {
        String sql = "DELETE FROM matches WHERE id = ? AND status = 'PENDING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }

    public int decidePending(Connection connection, long id, MatchStatus status, int score, Instant decidedAt)
            throws SQLException {
        String sql = "UPDATE matches SET status = ?, score = ?, decided_at = ? WHERE id = ? AND status = 'PENDING'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, score);
            statement.setString(3, decidedAt.toString());
            statement.setLong(4, id);
            return statement.executeUpdate();
        }
    }

    public void rejectPendingFor(Connection connection, long reportId, Instant decidedAt) throws SQLException {
        String sql = """
                UPDATE matches SET status = 'REJECTED', decided_at = ?
                WHERE status = 'PENDING' AND (lost_id = ? OR found_id = ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, decidedAt.toString());
            statement.setLong(2, reportId);
            statement.setLong(3, reportId);
            statement.executeUpdate();
        }
    }

    private static List<Match> readList(PreparedStatement statement) throws SQLException {
        List<Match> matches = new ArrayList<>();
        try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                matches.add(read(rows));
            }
        }
        return matches;
    }

    private static Match read(ResultSet row) throws SQLException {
        String decidedAt = row.getString("decided_at");
        return new Match(row.getLong("id"), row.getLong("lost_id"), row.getLong("found_id"),
                row.getInt("score"), MatchStatus.valueOf(row.getString("status")),
                Instant.parse(row.getString("created_at")), decidedAt == null ? null : Instant.parse(decidedAt));
    }
}
