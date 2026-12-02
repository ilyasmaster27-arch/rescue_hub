package controller;

import model.Match;
import model.Report;
import model.ReportKind;
import service.MatchScorer;
import service.MatchService;
import view.MainFrame;
import view.MainFrame.Page;
import view.MatchComparison;

public final class MatchController {
    private final MainFrame frame;
    private final UiTasks tasks;
    private final MatchService matches;
    private final MatchScorer scorer;

    public MatchController(MainFrame frame, UiTasks tasks, MatchService matches, MatchScorer scorer) {
        this.frame = frame;
        this.tasks = tasks;
        this.matches = matches;
        this.scorer = scorer;
        frame.matches().onOpen(this::openMatch);
        frame.history().onOpen(this::openMatch);
    }

    public void search(Report report) {
        tasks.run("Поиск совпадений для объявления №" + report.id() + "…", () -> matches.search(report.id()),
                found -> tasks.reload("Поиск завершён. Ожидают проверки: " + found.size(), () -> {
                    frame.matches().showFor(report.id());
                    frame.showPage(Page.MATCHES);
                }));
    }

    private void openMatch(Match match) {
        Report lost = frame.report(match.lostId());
        Report found = frame.report(match.foundId());
        MatchScorer.Score score = scorer.compare(lost.details(), found.details());
        switch (MatchComparison.open(frame, match, lost, found, score)) {
            case CONFIRM -> confirm(match);
            case REJECT -> reject(match);
            case CLOSE -> { }
        }
    }

    private void confirm(Match match) {
        if (frame.confirm("Подтверждение совпадения",
                "Подтвердить пару «" + ReportKind.LOST + " №" + match.lostId()
                        + "» и «" + ReportKind.FOUND + " №" + match.foundId()
                        + "»? Оба объявления будут завершены.",
                "Подтвердить")) {
            tasks.run("Подтверждение совпадения…", () -> {
                matches.confirm(match.id());
                return null;
            }, result -> tasks.reload("Пара подтверждена. Оба объявления завершены.",
                    () -> frame.showPage(Page.HISTORY)));
        }
    }

    private void reject(Match match) {
        tasks.run("Отклонение совпадения…", () -> {
            matches.reject(match.id());
            return null;
        }, result -> tasks.reload("Пара отклонена. Объявления остаются активными.", () -> {}));
    }
}
