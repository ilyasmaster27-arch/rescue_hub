package service;

import model.Report;
import model.ReportDraft;
import model.ReportDraft.Color;
import model.ReportDraft.District;
import model.ReportDraft.Size;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchScorerTest {
    private static final LocalDate LOST_DATE = LocalDate.of(2026, 11, 10);
    private final MatchScorer scorer = new MatchScorer();
    private final Report lost = report(ReportKind.LOST, Species.CAT, Size.MEDIUM, Color.GRAY,
            District.CENTRAL, 0, ReportStatus.OPEN);

    @Test
    void identicalTraitsScoreOneHundred() {
        var found = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, ReportStatus.OPEN);
        var score = scorer.score(lost, found).orElseThrow();
        assertEquals(new MatchScorer.Score(35, 30, 20, 15, 0), score);
        assertEquals(100, score.total());
    }

    @ParameterizedTest
    @CsvSource({"CENTRAL, GRAY, 85", "NORTH, GRAY, 50", "NORTH, BLACK, 20"})
    void scoresTheAssignmentExamples(District district, Color color, int expected) {
        var found = report(ReportKind.FOUND, Species.CAT, Size.SMALL, color, district, 3, ReportStatus.OPEN);
        var score = scorer.score(lost, found).orElseThrow();
        assertEquals(expected, score.total());
        assertEquals(0, score.size());
        assertEquals(20, score.date());
    }

    @ParameterizedTest
    @CsvSource({"7, 20", "8, 0"})
    void checksTheInclusiveDateWindow(int days, int expected) {
        var found = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, days, ReportStatus.OPEN);
        assertEquals(expected, scorer.score(lost, found).orElseThrow().date());
    }

    @Test
    void excludesDifferentSpecies() {
        var found = report(ReportKind.FOUND, Species.DOG, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, ReportStatus.OPEN);
        assertTrue(scorer.score(lost, found).isEmpty());
    }

    @Test
    void excludesAnimalsFoundBeforeTheyWentMissing() {
        var found = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, -1, ReportStatus.OPEN);
        assertTrue(scorer.score(lost, found).isEmpty());
    }

    @Test
    void excludesSameKindAndReversedPairs() {
        var found = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, ReportStatus.OPEN);
        assertTrue(scorer.score(lost, lost).isEmpty());
        assertTrue(scorer.score(found, lost).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = ReportStatus.class, names = {"ARCHIVED", "RESOLVED"})
    void excludesClosedReports(ReportStatus status) {
        var closedFound = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, status);
        var closedLost = report(ReportKind.LOST, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, status);
        var openFound = report(ReportKind.FOUND, Species.CAT, Size.MEDIUM, Color.GRAY,
                District.CENTRAL, 0, ReportStatus.OPEN);
        assertTrue(scorer.score(lost, closedFound).isEmpty());
        assertTrue(scorer.score(closedLost, openFound).isEmpty());
    }

    private static Report report(ReportKind kind, Species species, Size size, Color color, District district,
                                 int days, ReportStatus status) {
        return new Report(kind == ReportKind.LOST ? 1 : 2,
                new ReportDraft(kind, species, size, color, district, LOST_DATE.plusDays(days),
                        "Учебное описание", "test@example.invalid"),
                status, Instant.EPOCH);
    }
}
