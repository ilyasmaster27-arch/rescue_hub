package view;

import model.Match;
import model.Report;
import model.ReportKind;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class MatchesPanel extends JPanel {
    static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd.MM.uuuu, HH:mm")
            .withZone(ZoneId.systemDefault());

    private final boolean history;
    private final JLabel summary = Theme.muted("");
    private final JButton all = Theme.button("Показать все");
    private final JButton compare;
    private final RecordList<Match> records;
    private List<Match> matches = List.of();
    private Map<Long, Report> reports = Map.of();
    private Long focusId;
    private boolean busy;
    private boolean loaded;
    private Consumer<Match> openMatch = match -> {};

    MatchesPanel(boolean history) {
        super(new BorderLayout(0, 12));
        this.history = history;
        setOpaque(false);
        String[] columns = {ReportKind.LOST.toString(), ReportKind.FOUND.toString(),
                "Совпадение", history ? "Подтверждено" : "Добавлено"};
        records = new RecordList<>(columns, this::cell, this::openSelected);
        records.stylePhotoColumn(0, false);
        records.stylePhotoColumn(1, false);
        records.onSelection(event -> updateActions());
        compare = Theme.button(history ? "Открыть пару" : "Сравнить объявления");
        compare.addActionListener(event -> openSelected());
        all.addActionListener(event -> showFor(null));

        JPanel header = Theme.card(new BorderLayout(10, 0), 12);
        header.add(summary, BorderLayout.CENTER);
        all.setVisible(false);
        header.add(all, BorderLayout.EAST);
        summary.setText(history ? "Подтверждённые пары" : "Пары, ожидающие решения");

        JPanel actions = Theme.panel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        actions.add(compare);
        add(header, BorderLayout.NORTH);
        add(records, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        updateActions();
    }

    public void onOpen(Consumer<Match> action) {
        openMatch = action;
    }

    public void showFor(Long reportId) {
        focusId = reportId;
        if (loaded) {
            applyFilter();
        }
    }

    void display(List<Match> matches, Map<Long, Report> reports) {
        this.matches = matches;
        this.reports = reports;
        loaded = true;
        applyFilter();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateActions();
    }

    void showLoadFailure() {
        records.showRows(List.of(), "Не удалось загрузить пары.");
    }

    private void applyFilter() {
        List<Match> rows = focusId == null ? matches : matches.stream()
                .filter(match -> match.lostId() == focusId || match.foundId() == focusId).toList();
        all.setVisible(focusId != null);
        String label = history ? "Подтверждённые пары" : "Пары, ожидающие решения";
        if (focusId != null) {
            label = "По объявлению №" + focusId;
        }
        summary.setText(label + " · " + rows.size());
        String emptyMessage = history ? "Подтверждённых пар пока нет."
                : focusId != null ? "Для этого объявления нет пар, ожидающих решения."
                : "Откройте активное объявление в каталоге, чтобы найти совпадения.";
        records.showRows(rows, emptyMessage);
        updateActions();
    }

    private Object cell(Match match, int column) {
        return switch (column) {
            case 0 -> reportCell(match.lostId());
            case 1 -> reportCell(match.foundId());
            case 2 -> match.score() + " %";
            default -> TIMESTAMP.format(history ? match.decidedAt() : match.createdAt());
        };
    }

    private RecordList.PhotoCell reportCell(long id) {
        var draft = reports.get(id).details();
        return new RecordList.PhotoCell(draft.photo(), "№" + id + " · " + draft.species());
    }

    private void updateActions() {
        compare.setEnabled(!busy && records.selected().isPresent());
        all.setEnabled(!busy);
    }

    private void openSelected() {
        if (!busy) {
            records.selected().ifPresent(openMatch);
        }
    }
}
