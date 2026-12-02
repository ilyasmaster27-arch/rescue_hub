package service;

import model.Report;
import model.ReportDraft;
import model.ReportKind;
import model.ReportStatus;

import java.time.temporal.ChronoUnit;
import java.util.Optional;

public final class MatchScorer {
    public static final int MINIMUM_SCORE = 50;
    public static final int DATE_WINDOW_DAYS = 7;

    public record Score(int district, int color, int date, int size, long daysApart) {
        public int total() {
            return district + color + date + size;
        }
    }

    public Optional<Score> score(Report lost, Report found) {
        ReportDraft a = lost.details();
        ReportDraft b = found.details();
        if (lost.status() != ReportStatus.OPEN || found.status() != ReportStatus.OPEN
                || a.kind() != ReportKind.LOST || b.kind() != ReportKind.FOUND
                || a.species() != b.species() || b.eventDate().isBefore(a.eventDate())) {
            return Optional.empty();
        }
        return Optional.of(compare(a, b));
    }

    public Score compare(ReportDraft lost, ReportDraft found) {
        long days = ChronoUnit.DAYS.between(lost.eventDate(), found.eventDate());
        return new Score(
                lost.district() == found.district() ? 35 : 0,
                lost.color() == found.color() ? 30 : 0,
                days >= 0 && days <= DATE_WINDOW_DAYS ? 20 : 0,
                lost.size() == found.size() ? 15 : 0,
                days
        );
    }
}
