package service;

import model.Match;
import model.MatchStatus;
import model.Report;
import model.ReportKind;
import model.ReportStatus;
import repository.MatchRepository;
import repository.ReportRepository;
import repository.SQLiteConnection;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class MatchService {
    public record Snapshot(List<Report> reports, List<Match> pending, List<Match> history) {}

    private final SQLiteConnection database;
    private final ReportRepository reports;
    private final MatchRepository matches;
    private final MatchScorer scorer;

    public MatchService(SQLiteConnection database, ReportRepository reports, MatchRepository matches, MatchScorer scorer) {
        this.database = database;
        this.reports = reports;
        this.matches = matches;
        this.scorer = scorer;
    }

    public Snapshot snapshot() throws SQLException, IOException {
        return Transactions.run(database, connection -> new Snapshot(
                List.copyOf(reports.list(connection)),
                List.copyOf(matches.list(connection, MatchStatus.PENDING)),
                List.copyOf(matches.list(connection, MatchStatus.CONFIRMED))));
    }

    public List<Match> search(long reportId) throws SQLException, IOException {
        return Transactions.run(database, connection -> {
            Report anchor = requireReport(connection, reportId);
            if (anchor.status() != ReportStatus.OPEN) {
                throw new IllegalStateException("Поиск доступен только для активного объявления.");
            }
            refreshPending(connection, reportId);
            boolean lookingForFound = anchor.details().kind() == ReportKind.LOST;
            ReportKind otherKind = lookingForFound ? ReportKind.FOUND : ReportKind.LOST;
            for (Report candidate : reports.findCandidates(connection, otherKind, anchor.details().species())) {
                Report lost = lookingForFound ? anchor : candidate;
                Report found = lookingForFound ? candidate : anchor;
                Optional<MatchScorer.Score> score = candidateScore(lost, found);
                if (score.isPresent()) {
                    matches.saveCandidate(connection, lost.id(), found.id(), score.get().total());
                }
            }
            return List.copyOf(matches.pendingFor(connection, reportId));
        });
    }

    void refreshPending(Connection connection, long reportId) throws SQLException {
        for (Match pending : matches.pendingFor(connection, reportId)) {
            Report lost = requireReport(connection, pending.lostId());
            Report found = requireReport(connection, pending.foundId());
            Optional<MatchScorer.Score> score = candidateScore(lost, found);
            if (score.isPresent()) {
                matches.updatePendingScore(connection, pending.id(), score.get().total());
            } else {
                matches.deletePending(connection, pending.id());
            }
        }
    }

    public void confirm(long matchId) throws SQLException, IOException {
        Transactions.run(database, connection -> {
            Match pending = requirePending(connection, matchId);
            Report lost = requireReport(connection, pending.lostId());
            Report found = requireReport(connection, pending.foundId());
            int score = candidateScore(lost, found).orElseThrow(() ->
                    new IllegalStateException("Пара больше не подходит для подтверждения. Обновите список.")).total();
            Instant decidedAt = Instant.now();
            decide(connection, pending, MatchStatus.CONFIRMED, score, decidedAt);
            if (reports.updateOpenStatus(connection, lost.id(), ReportStatus.RESOLVED) != 1
                    || reports.updateOpenStatus(connection, found.id(), ReportStatus.RESOLVED) != 1) {
                throw new IllegalStateException("Оба объявления должны быть активными.");
            }
            matches.rejectPendingFor(connection, lost.id(), decidedAt);
            matches.rejectPendingFor(connection, found.id(), decidedAt);
            return null;
        });
    }

    public void reject(long matchId) throws SQLException, IOException {
        Transactions.run(database, connection -> {
            Match pending = requirePending(connection, matchId);
            decide(connection, pending, MatchStatus.REJECTED, pending.score(), Instant.now());
            return null;
        });
    }

    private void decide(Connection connection, Match pending, MatchStatus status, int score, Instant decidedAt)
            throws SQLException {
        if (matches.decidePending(connection, pending.id(), status, score, decidedAt) != 1) {
            throw new IllegalStateException("По этой паре уже принято решение.");
        }
    }

    private Optional<MatchScorer.Score> candidateScore(Report lost, Report found) {
        return scorer.score(lost, found).filter(score -> score.total() >= MatchScorer.MINIMUM_SCORE);
    }

    private Match requirePending(Connection connection, long matchId) throws SQLException {
        return matches.find(connection, matchId).filter(match -> match.status() == MatchStatus.PENDING)
                .orElseThrow(() -> new IllegalStateException("По этой паре уже принято решение или она больше недоступна."));
    }

    private Report requireReport(Connection connection, long reportId) throws SQLException {
        return reports.find(connection, reportId)
                .orElseThrow(() -> new IllegalStateException("Объявление №" + reportId + " не найдено."));
    }
}
