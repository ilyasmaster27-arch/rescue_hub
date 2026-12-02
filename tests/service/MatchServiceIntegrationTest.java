package service;

import model.Match;
import model.MatchStatus;
import model.Report;
import model.ReportDraft;
import model.ReportDraft.Color;
import model.ReportDraft.District;
import model.ReportDraft.Size;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repository.MatchRepository;
import repository.ReportRepository;
import repository.SQLiteConnection;

import java.nio.file.Path;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchServiceIntegrationTest {
    @TempDir Path temporaryDirectory;

    private SQLiteConnection database;
    private MatchRepository matchRepository;
    private MatchService matches;
    private ReportService reports;
    private final LocalDate eventDate = LocalDate.now().minusDays(10);

    @BeforeEach
    void initializeDatabase() throws Exception {
        database = new SQLiteConnection(temporaryDirectory.resolve("test.db"));
        matchRepository = new MatchRepository();
        var reportRepository = new ReportRepository();
        matches = new MatchService(database, reportRepository, matchRepository, new MatchScorer());
        reports = new ReportService(database, reportRepository, matchRepository, matches);
        reports.initialize(false);
    }

    @Test
    void repeatSearchIsStableAndRejectedPairDoesNotReopen() throws Exception {
        addCompetingReports();
        reports.create(draft(ReportKind.FOUND, District.NORTH, Color.GRAY, Size.SMALL));
        reports.create(draft(ReportKind.FOUND, District.NORTH, Color.BLACK, Size.LARGE));
        var initial = matches.search(1);
        assertEquals(List.of(2L, 3L, 4L), initial.stream().map(Match::foundId).toList());
        assertEquals(List.of(100, 100, 50), initial.stream().map(Match::score).toList());
        assertEquals(initial, matches.search(1));
        assertEquals(List.of(initial.get(0)), matches.search(2));

        matches.reject(initial.get(0).id());
        assertEquals(initial.subList(1, 3), matches.search(1));
        assertEquals(ReportStatus.OPEN, status(1));
        assertEquals(ReportStatus.OPEN, status(2));
        assertEquals(MatchStatus.REJECTED, persisted(initial.get(0).id()).status());
        assertThrows(IllegalStateException.class, () -> matches.reject(initial.get(0).id()));
    }

    @Test
    void confirmationClosesBothReportsAndRejectsCompetitorsOnBothSides() throws Exception {
        addCompetingReports();
        reports.create(draft(ReportKind.LOST, District.CENTRAL, Color.GRAY, Size.MEDIUM));
        List<Match> candidates = matches.search(1);
        Match competingLost = matches.search(4).get(0);
        Match selected = candidates.get(0);

        matches.confirm(selected.id());

        assertEquals(ReportStatus.RESOLVED, status(1));
        assertEquals(ReportStatus.RESOLVED, status(2));
        assertEquals(ReportStatus.OPEN, status(3));
        assertEquals(ReportStatus.OPEN, status(4));
        var history = matches.snapshot().history();
        assertEquals(1, history.size());
        assertEquals(selected.id(), history.get(0).id());
        assertEquals(MatchStatus.CONFIRMED, history.get(0).status());
        assertNotNull(history.get(0).decidedAt());
        for (long id : List.of(candidates.get(1).id(), competingLost.id())) {
            Match rejected = persisted(id);
            assertEquals(MatchStatus.REJECTED, rejected.status());
            assertEquals(history.get(0).decidedAt(), rejected.decidedAt());
        }
        assertThrows(IllegalStateException.class, () -> matches.confirm(selected.id()));
        assertThrows(IllegalStateException.class, () -> reports.archive(2));
        assertTrue(matches.search(3).stream().noneMatch(match -> match.lostId() == 1));

        var reopened = new MatchService(new SQLiteConnection(temporaryDirectory.resolve("test.db")),
                new ReportRepository(), new MatchRepository(), new MatchScorer());
        assertEquals(history, reopened.snapshot().history());
        assertEquals(4, reopened.snapshot().reports().size());
    }

    @Test
    void rollsBackDecisionAndFirstReportWhenSecondReportUpdateFails() throws Exception {
        addCompetingReports();
        var candidates = matches.search(1);
        long matchId = candidates.get(0).id();
        try (var connection = database.open(); var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TRIGGER fail_second_report BEFORE UPDATE OF status ON reports
                    WHEN OLD.kind = 'FOUND' AND NEW.status = 'RESOLVED'
                    BEGIN
                        SELECT RAISE(ABORT, 'test mid-transaction failure');
                    END
                    """);
        }

        assertThrows(SQLException.class, () -> matches.confirm(matchId));

        assertEquals(ReportStatus.OPEN, status(1));
        assertEquals(ReportStatus.OPEN, status(2));
        assertEquals(candidates, matches.snapshot().pending());
        assertTrue(matches.snapshot().history().isEmpty());
        assertNull(persisted(matchId).decidedAt());
        try (var connection = database.open(); var statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER fail_second_report");
        }
        matches.confirm(matchId);
        assertEquals(1, matches.snapshot().history().size());
    }

    @Test
    void editingRecalculatesOrRemovesOnlyPendingPairs() throws Exception {
        addCompetingReports();
        List<Match> candidates = matches.search(1);
        matches.reject(candidates.get(1).id());

        reports.edit(2, draft(ReportKind.FOUND, District.NORTH, Color.GRAY, Size.SMALL));
        assertEquals(50, matches.snapshot().pending().get(0).score());
        assertEquals(candidates.get(0).id(), matches.snapshot().pending().get(0).id());
        reports.edit(2, draft(ReportKind.FOUND, District.NORTH, Color.BLACK, Size.SMALL));

        assertTrue(matches.snapshot().pending().isEmpty());
        assertTrue(matches.search(1).isEmpty());
        assertEquals(MatchStatus.REJECTED, persisted(candidates.get(1).id()).status());
        try (var connection = database.open()) {
            assertTrue(matchRepository.find(connection, candidates.get(0).id()).isEmpty());
        }
    }

    @Test
    void confirmationRejectsAStaleCandidateAfterRereadingBothReports() throws Exception {
        addCompetingReports();
        Match selected = matches.search(1).get(0);
        try (var connection = database.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    UPDATE reports SET district = 'NORTH', color = 'BLACK', size = 'SMALL' WHERE id = 2
                    """);
        }

        assertThrows(IllegalStateException.class, () -> matches.confirm(selected.id()));
        assertEquals(ReportStatus.OPEN, status(1));
        assertEquals(ReportStatus.OPEN, status(2));
        assertEquals(MatchStatus.PENDING, persisted(selected.id()).status());
        assertTrue(matches.search(1).stream().noneMatch(match -> match.foundId() == 2));
    }

    @Test
    void archivesReportAndRejectsAllOfItsPendingPairs() throws Exception {
        addCompetingReports();
        List<Match> candidates = matches.search(1);
        reports.archive(1);

        assertEquals(ReportStatus.ARCHIVED, status(1));
        assertEquals(ReportStatus.OPEN, status(2));
        assertTrue(matches.snapshot().pending().isEmpty());
        for (Match candidate : candidates) {
            assertEquals(MatchStatus.REJECTED, persisted(candidate.id()).status());
            assertNotNull(persisted(candidate.id()).decidedAt());
        }
        assertThrows(IllegalStateException.class, () -> matches.search(1));
        assertThrows(IllegalStateException.class,
                () -> reports.edit(1, draft(ReportKind.LOST, District.CENTRAL, Color.GRAY, Size.MEDIUM)));
    }

    @Test
    void validatesInputAndTrimsTextBeforeSaving() throws Exception {
        var blank = new ReportDraft(ReportKind.LOST, Species.CAT, Size.MEDIUM, Color.GRAY, District.CENTRAL,
                eventDate, "\u00a0".repeat(12), "test@example.invalid");
        var future = new ReportDraft(ReportKind.LOST, Species.CAT, Size.MEDIUM, Color.GRAY, District.CENTRAL,
                LocalDate.now().plusDays(1), "Учебное описание", "test@example.invalid");
        assertThrows(IllegalArgumentException.class, () -> reports.create(blank));
        assertThrows(IllegalArgumentException.class, () -> reports.create(future));
        assertTrue(matches.snapshot().reports().isEmpty());

        var padded = new ReportDraft(ReportKind.LOST, Species.CAT, Size.MEDIUM, Color.GRAY, District.CENTRAL,
                eventDate, "  Учебное описание  ", "  test@example.invalid  ");
        reports.create(padded);
        var saved = matches.snapshot().reports().get(0);
        assertEquals(ReportStatus.OPEN, saved.status());
        assertEquals("Учебное описание", saved.details().description());
        assertEquals("test@example.invalid", saved.details().contact());
    }

    @Test
    void seedContainsThirtyReportsIncludingTheReferenceAndCompetingPairs() throws Exception {
        reports.initialize(true);
        reports.initialize(true);
        List<Report> seeded = matches.snapshot().reports();
        assertEquals(30, seeded.size());
        assertEquals(15, seeded.stream().filter(report -> report.details().kind() == ReportKind.LOST).count());
        assertEquals(15, seeded.stream().filter(report -> report.details().kind() == ReportKind.FOUND).count());
        assertEquals(5, seeded.stream().map(report -> report.details().district()).distinct().count());
        List<Match> candidates = matches.search(1);
        assertEquals(85, candidates.stream().filter(match -> match.foundId() == 16).findFirst().orElseThrow().score());
        assertEquals(50, candidates.stream().filter(match -> match.foundId() == 17).findFirst().orElseThrow().score());
        assertTrue(candidates.stream().noneMatch(match -> List.of(23L, 24L, 25L, 26L, 27L).contains(match.foundId())));
        for (int id = 2; id <= 6; id++) {
            assertTrue(matches.search(id).stream().anyMatch(match -> match.score() >= MatchScorer.MINIMUM_SCORE));
        }
    }

    @Test
    void addsPhotoStorageToExistingDatabaseAndPersistsReplacementAndRemoval() throws Exception {
        var original = draft(ReportKind.LOST, District.CENTRAL, Color.GRAY, Size.MEDIUM);
        reports.create(original);
        try (var connection = database.open(); var statement = connection.createStatement()) {
            statement.executeUpdate("DROP TABLE report_photos");
        }

        reports.initialize(false);
        var existing = matches.snapshot().reports().get(0);
        assertEquals(original, existing.details());

        Path file = temporaryDirectory.resolve("photo.png");
        var image = new BufferedImage(1200, 600, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(image, "PNG", file.toFile());
        var photo = ReportImages.read(file);
        var fullImage = ReportImages.preview(photo, 2000, 2000);
        assertEquals(720, fullImage.getWidth());
        assertEquals(360, fullImage.getHeight());

        var withPhoto = new ReportDraft(original.kind(), original.species(), original.size(), original.color(),
                original.district(), original.eventDate(), original.description(), original.contact(), photo);
        reports.create(withPhoto);
        image.setRGB(0, 0, 0xffffff);
        ImageIO.write(image, "PNG", file.toFile());
        var replacement = ReportImages.read(file);
        reports.edit(1, new ReportDraft(original.kind(), original.species(), original.size(), original.color(),
                original.district(), original.eventDate(), original.description(), original.contact(), replacement));
        var reopened = new MatchService(new SQLiteConnection(temporaryDirectory.resolve("test.db")),
                new ReportRepository(), new MatchRepository(), new MatchScorer());
        var saved = reopened.snapshot().reports();
        assertArrayEquals(photo.jpeg(), saved.get(0).details().photo().jpeg());
        assertArrayEquals(replacement.jpeg(), saved.get(1).details().photo().jpeg());
        reports.edit(1, original);
        assertNull(reopened.snapshot().reports().get(1).details().photo());
    }

    @Test
    void sqliteRejectsMissingForeignKeyAndOutOfRangeScore() throws Exception {
        addCompetingReports();
        try (var connection = database.open(); var statement = connection.createStatement()) {
            assertThrows(SQLException.class,
                    () -> statement.executeUpdate("INSERT INTO matches (lost_id, found_id, score) VALUES (1, 999, 80)"));
            assertThrows(SQLException.class,
                    () -> statement.executeUpdate("INSERT INTO matches (lost_id, found_id, score) VALUES (1, 2, 101)"));
        }
    }

    private void addCompetingReports() throws Exception {
        reports.create(draft(ReportKind.LOST, District.CENTRAL, Color.GRAY, Size.MEDIUM));
        reports.create(draft(ReportKind.FOUND, District.CENTRAL, Color.GRAY, Size.MEDIUM));
        reports.create(draft(ReportKind.FOUND, District.CENTRAL, Color.GRAY, Size.MEDIUM));
    }

    private ReportDraft draft(ReportKind kind, District district, Color color, Size size) {
        return new ReportDraft(kind, Species.CAT, size, color, district, eventDate,
                "Учебное описание", "test@example.invalid");
    }

    private ReportStatus status(long reportId) throws Exception {
        return matches.snapshot().reports().stream().filter(report -> report.id() == reportId)
                .findFirst().orElseThrow().status();
    }

    private Match persisted(long matchId) throws SQLException {
        try (var connection = database.open()) {
            return matchRepository.find(connection, matchId).orElseThrow();
        }
    }
}
