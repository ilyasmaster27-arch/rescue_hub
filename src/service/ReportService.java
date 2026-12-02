package service;

import model.ReportDraft;
import model.ReportStatus;
import repository.MatchRepository;
import repository.ReportRepository;
import repository.SQLiteConnection;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.regex.Pattern;

public final class ReportService {
    private static final Pattern EDGE_WHITESPACE =
            Pattern.compile("\\A\\s+|(?<!\\s)\\s+\\z", Pattern.UNICODE_CHARACTER_CLASS);

    private final SQLiteConnection database;
    private final ReportRepository reports;
    private final MatchRepository matches;
    private final MatchService matchService;

    public ReportService(SQLiteConnection database, ReportRepository reports, MatchRepository matches,
                         MatchService matchService) {
        this.database = database;
        this.reports = reports;
        this.matches = matches;
        this.matchService = matchService;
    }

    public void initialize(boolean seed) throws IOException, SQLException {
        database.initialize();
        if (seed) {
            Transactions.run(database, connection -> {
                if (reports.list(connection).isEmpty()) {
                    database.executeScript(connection, "/seed.sql");
                }
                return null;
            });
        }
    }

    public void create(ReportDraft draft) throws SQLException, IOException {
        ReportDraft validated = validate(draft);
        Transactions.run(database, connection -> {
            long id = reports.insert(connection, validated);
            if (validated.photo() != null) {
                reports.savePhoto(connection, id, validated.photo());
            }
            return null;
        });
    }

    public void edit(long reportId, ReportDraft draft) throws SQLException, IOException {
        ReportDraft validated = validate(draft);
        Transactions.run(database, connection -> {
            requireOpen(reports.updateOpen(connection, reportId, validated));
            reports.savePhoto(connection, reportId, validated.photo());
            matchService.refreshPending(connection, reportId);
            return null;
        });
    }

    public void archive(long reportId) throws SQLException, IOException {
        Transactions.run(database, connection -> {
            requireOpen(reports.updateOpenStatus(connection, reportId, ReportStatus.ARCHIVED));
            matches.rejectPendingFor(connection, reportId, Instant.now());
            return null;
        });
    }

    private static void requireOpen(int updated) {
        if (updated != 1) {
            throw new IllegalStateException("Действие доступно только для активного объявления.");
        }
    }

    private static ReportDraft validate(ReportDraft draft) {
        if (draft.kind() == null || draft.species() == null || draft.size() == null
                || draft.color() == null || draft.district() == null) {
            throw new IllegalArgumentException("Выберите тип, вид, размер, окрас и район.");
        }
        if (draft.eventDate() == null || draft.eventDate().getYear() < 1) {
            throw new IllegalArgumentException("Укажите дату происшествия в формате ГГГГ-ММ-ДД.");
        }
        if (draft.eventDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Дата происшествия не может быть в будущем.");
        }
        String description = validateText(draft.description(), 10, 500, "Описание");
        String contact = validateText(draft.contact(), 3, 80, "Контакт");
        return new ReportDraft(draft.kind(), draft.species(), draft.size(), draft.color(),
                draft.district(), draft.eventDate(), description, contact, draft.photo());
    }

    private static String validateText(String text, int min, int max, String label) {
        String trimmed = text == null ? "" : EDGE_WHITESPACE.matcher(text).replaceAll("");
        int length = trimmed.codePointCount(0, trimmed.length());
        if (length < min || length > max || trimmed.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("%s: введите от %d до %d символов.".formatted(label, min, max));
        }
        return trimmed;
    }
}
