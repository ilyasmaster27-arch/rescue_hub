package repository;

import model.Report;
import model.ReportDraft;
import model.ReportDraft.Color;
import model.ReportDraft.District;
import model.ReportDraft.Size;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ReportRepository {
    public List<Report> list(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT * FROM reports ORDER BY event_date DESC, id DESC")) {
            return readList(rows);
        }
    }

    public Optional<Report> find(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM reports WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows)) : Optional.empty();
            }
        }
    }

    public List<Report> findCandidates(Connection connection, ReportKind kind, Species species) throws SQLException {
        String sql = "SELECT * FROM reports WHERE status = 'OPEN' AND kind = ? AND species = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, kind.name());
            statement.setString(2, species.name());
            try (ResultSet rows = statement.executeQuery()) {
                return readList(rows);
            }
        }
    }

    public void insert(Connection connection, ReportDraft draft) throws SQLException {
        String sql = """
                INSERT INTO reports (kind, species, size, color, district, event_date, description, contact)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setDraft(statement, draft);
            statement.executeUpdate();
        }
    }

    public int updateOpen(Connection connection, long id, ReportDraft draft) throws SQLException {
        String sql = """
                UPDATE reports SET kind = ?, species = ?, size = ?, color = ?, district = ?, event_date = ?,
                    description = ?, contact = ? WHERE id = ? AND status = 'OPEN'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setDraft(statement, draft);
            statement.setLong(9, id);
            return statement.executeUpdate();
        }
    }

    public int updateOpenStatus(Connection connection, long id, ReportStatus status) throws SQLException {
        String sql = "UPDATE reports SET status = ? WHERE id = ? AND status = 'OPEN'";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, id);
            return statement.executeUpdate();
        }
    }

    private static void setDraft(PreparedStatement statement, ReportDraft draft) throws SQLException {
        statement.setString(1, draft.kind().name());
        statement.setString(2, draft.species().name());
        statement.setString(3, draft.size().name());
        statement.setString(4, draft.color().name());
        statement.setString(5, draft.district().name());
        statement.setString(6, draft.eventDate().toString());
        statement.setString(7, draft.description());
        statement.setString(8, draft.contact());
    }

    private static List<Report> readList(ResultSet rows) throws SQLException {
        List<Report> reports = new ArrayList<>();
        while (rows.next()) {
            reports.add(read(rows));
        }
        return reports;
    }

    private static Report read(ResultSet row) throws SQLException {
        ReportDraft draft = new ReportDraft(ReportKind.valueOf(row.getString("kind")),
                Species.valueOf(row.getString("species")), Size.valueOf(row.getString("size")),
                Color.valueOf(row.getString("color")), District.valueOf(row.getString("district")),
                LocalDate.parse(row.getString("event_date")), row.getString("description"), row.getString("contact"));
        return new Report(row.getLong("id"), draft, ReportStatus.valueOf(row.getString("status")),
                Instant.parse(row.getString("created_at")));
    }
}
