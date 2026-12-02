package repository;

import model.Report;
import model.ReportDraft;
import model.ReportDraft.Color;
import model.ReportDraft.District;
import model.ReportDraft.Size;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportPhoto;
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
        String sql = """
                SELECT reports.*, report_photos.image FROM reports
                LEFT JOIN report_photos ON report_photos.report_id = reports.id
                ORDER BY reports.event_date DESC, reports.id DESC
                """;
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            return readList(rows, true);
        }
    }

    public Optional<Report> find(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM reports WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(read(rows, false)) : Optional.empty();
            }
        }
    }

    public List<Report> findCandidates(Connection connection, ReportKind kind, Species species) throws SQLException {
        String sql = "SELECT * FROM reports WHERE status = 'OPEN' AND kind = ? AND species = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, kind.name());
            statement.setString(2, species.name());
            try (ResultSet rows = statement.executeQuery()) {
                return readList(rows, false);
            }
        }
    }

    public long insert(Connection connection, ReportDraft draft) throws SQLException {
        String sql = """
                INSERT INTO reports (kind, species, size, color, district, event_date, description, contact)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setDraft(statement, draft);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Не получен номер нового объявления.");
                }
                return result.getLong(1);
            }
        }
    }

    public void savePhoto(Connection connection, long reportId, ReportPhoto photo) throws SQLException {
        String sql = photo == null ? "DELETE FROM report_photos WHERE report_id = ?" : """
                INSERT INTO report_photos (report_id, image) VALUES (?, ?)
                ON CONFLICT (report_id) DO UPDATE SET image = excluded.image
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, reportId);
            if (photo != null) {
                statement.setBytes(2, photo.jpeg());
            }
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

    private static List<Report> readList(ResultSet rows, boolean includePhoto) throws SQLException {
        List<Report> reports = new ArrayList<>();
        while (rows.next()) {
            reports.add(read(rows, includePhoto));
        }
        return reports;
    }

    private static Report read(ResultSet row, boolean includePhoto) throws SQLException {
        byte[] jpeg = includePhoto ? row.getBytes("image") : null;
        ReportDraft draft = new ReportDraft(ReportKind.valueOf(row.getString("kind")),
                Species.valueOf(row.getString("species")), Size.valueOf(row.getString("size")),
                Color.valueOf(row.getString("color")), District.valueOf(row.getString("district")),
                LocalDate.parse(row.getString("event_date")), row.getString("description"), row.getString("contact"),
                jpeg == null ? null : new ReportPhoto(jpeg));
        return new Report(row.getLong("id"), draft, ReportStatus.valueOf(row.getString("status")),
                Instant.parse(row.getString("created_at")));
    }
}
