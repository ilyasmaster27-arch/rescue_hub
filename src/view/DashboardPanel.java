package view;

import com.formdev.flatlaf.FlatClientProperties;
import model.Report;
import model.ReportKind;
import model.ReportStatus;
import service.MatchService.Snapshot;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public final class DashboardPanel extends JPanel {
    private final JLabel lost = number();
    private final JLabel found = number();
    private final JLabel pending = number();
    private final JLabel confirmed = number();
    private final JPanel recent = Theme.panel(new GridLayout(0, 1, 0, 5));
    private List<JButton> recentButtons = List.of();
    private final Consumer<Report> openReport;

    DashboardPanel(Runnable openCatalog, Runnable openMatches, Consumer<Report> openReport) {
        super(new BorderLayout());
        this.openReport = openReport;
        setOpaque(false);

        JPanel summary = Theme.panel(new GridLayout(1, 4, 12, 0));
        summary.add(metric("Активные пропажи", lost, Glyph.SEARCH));
        summary.add(metric("Активные находки", found, Glyph.PAW));
        summary.add(metric("Ожидают проверки", pending, Glyph.HISTORY));
        summary.add(metric("Завершённые пары", confirmed, Glyph.CHECK));

        JPanel activity = Theme.card(new BorderLayout(0, 8), 13);
        activity.add(Theme.heading("Последние активные объявления", "h3"), BorderLayout.NORTH);
        recent.add(Theme.muted("Загрузка объявлений…"));
        activity.add(recent, BorderLayout.CENTER);

        JPanel content = Theme.panel(new BorderLayout(0, 12));
        content.add(summary, BorderLayout.NORTH);
        JPanel details = Theme.panel(new BorderLayout(0, 12));
        details.add(workflow(openCatalog, openMatches), BorderLayout.NORTH);
        details.add(activity, BorderLayout.CENTER);
        content.add(details, BorderLayout.CENTER);

        JPanel viewport = Theme.panel(new BorderLayout());
        viewport.add(content, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(viewport);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        add(scroll);
    }

    void display(Snapshot snapshot) {
        List<Report> active = snapshot.reports().stream()
                .filter(report -> report.status() == ReportStatus.OPEN).toList();
        long lostCount = active.stream().filter(report -> report.details().kind() == ReportKind.LOST).count();
        lost.setText(Long.toString(lostCount));
        found.setText(Long.toString(active.size() - lostCount));
        pending.setText(Integer.toString(snapshot.pending().size()));
        confirmed.setText(Integer.toString(snapshot.history().size()));
        recent.removeAll();
        recentButtons = active.stream()
                .sorted(Comparator.comparing(Report::createdAt).thenComparingLong(Report::id).reversed())
                .limit(3).map(this::recentButton).toList();
        if (recentButtons.isEmpty()) {
            recent.add(Theme.muted("Активных объявлений пока нет."));
        } else {
            recentButtons.forEach(recent::add);
        }
        recent.revalidate();
        recent.repaint();
    }

    void setBusy(boolean busy) {
        recentButtons.forEach(button -> button.setEnabled(!busy));
    }

    private JButton recentButton(Report report) {
        var draft = report.details();
        JButton button = Theme.button("№" + report.id() + "   ·   " + draft.kind() + "   ·   " + draft.species()
                + "   ·   " + draft.district() + "   ·   " + ReportsPanel.DATE.format(draft.eventDate()));
        button.setIcon(Glyph.ARROW.icon(Theme.ACCENT));
        button.setHorizontalTextPosition(SwingConstants.LEADING);
        button.setHorizontalAlignment(SwingConstants.LEADING);
        button.setIconTextGap(12);
        button.setMargin(new Insets(7, 14, 7, 14));
        button.putClientProperty(FlatClientProperties.STYLE,
                "background: #F4F8F6; hoverBackground: #E2F1EB; focusedBackground: #E2F1EB");
        button.setBorderPainted(false);
        button.addActionListener(event -> openReport.accept(report));
        return button;
    }

    private static JPanel workflow(Runnable openCatalog, Runnable openMatches) {
        JPanel card = new JPanel(new BorderLayout(0, 9));
        card.setBackground(Theme.HERO);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 22");
        JLabel title = Theme.heading("Подбор совпадений", "h2");
        title.setForeground(Color.WHITE);
        card.add(title, BorderLayout.NORTH);
        JLabel hint = new JLabel("<html>Откройте активное объявление и выберите «Найти совпадения».</html>");
        hint.setForeground(Theme.ACCENT_LIGHT);
        card.add(hint, BorderLayout.CENTER);
        JPanel actions = Theme.panel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        JButton catalog = Theme.button("Открыть каталог");
        catalog.setIcon(Glyph.ARROW.icon(Theme.ACCENT));
        catalog.addActionListener(event -> openCatalog.run());
        JButton matches = Theme.button("Проверить совпадения");
        matches.putClientProperty(FlatClientProperties.STYLE,
                "background: #20594D; foreground: #FFFFFF; hoverBackground: #28695A");
        matches.setBorderPainted(false);
        matches.addActionListener(event -> openMatches.run());
        actions.add(catalog);
        JPanel actionGap = Theme.panel(new BorderLayout());
        actionGap.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        actionGap.add(matches);
        actions.add(actionGap);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel number() {
        return Theme.heading("—", "h00");
    }

    private static JPanel metric(String title, JLabel number, Glyph icon) {
        JPanel card = Theme.card(new BorderLayout(0, 4), 12);
        JPanel iconRow = Theme.panel(new BorderLayout());
        iconRow.add(Theme.iconTile(icon), BorderLayout.WEST);
        card.add(iconRow, BorderLayout.NORTH);
        card.add(number, BorderLayout.CENTER);
        card.add(Theme.muted(title), BorderLayout.SOUTH);
        return card;
    }
}
