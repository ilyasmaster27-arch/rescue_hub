package controller;

import model.Report;
import service.ReportService;
import view.MainFrame;
import view.ReportDetails;
import view.ReportForm;

public final class ReportController {
    private final MainFrame frame;
    private final UiTasks tasks;
    private final ReportService reports;
    private final MatchController matches;

    public ReportController(MainFrame frame, UiTasks tasks, ReportService reports, MatchController matches) {
        this.frame = frame;
        this.tasks = tasks;
        this.reports = reports;
        this.matches = matches;
        frame.onCreate(() -> showForm(null));
        frame.reports().onOpen(this::openReport);
    }

    private void openReport(Report report) {
        switch (ReportDetails.open(frame, report)) {
            case EDIT -> showForm(report);
            case SEARCH -> matches.search(report);
            case ARCHIVE -> archive(report);
            case CLOSE -> { }
        }
    }

    private void showForm(Report existing) {
        ReportForm form = new ReportForm(frame, existing);
        form.onSave(draft -> {
            form.setSaving(true);
            tasks.run("Сохранение объявления…", () -> {
                if (existing == null) {
                    reports.create(draft);
                } else {
                    reports.edit(existing.id(), draft);
                }
                return null;
            }, result -> {
                form.dispose();
                tasks.reload("Объявление сохранено.", () -> {});
            }, error -> {
                form.setSaving(false);
                form.showError(error);
            });
        });
        form.setVisible(true);
    }

    private void archive(Report report) {
        if (frame.confirm("Архивирование",
                "Архивировать объявление №" + report.id() + "? Его ожидающие пары будут отклонены.",
                "В архив")) {
            tasks.run("Архивирование объявления…", () -> {
                reports.archive(report.id());
                return null;
            }, result -> tasks.reload("Объявление №" + report.id() + " перемещено в архив.", () -> {}));
        }
    }
}
