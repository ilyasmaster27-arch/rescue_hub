package view;

import model.Match;
import model.MatchStatus;
import model.Report;
import service.MatchScorer.Score;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

public final class MatchComparison {
    public enum Action { CONFIRM, REJECT, CLOSE }

    private MatchComparison() {}

    public static Action open(JFrame owner, Match match, Report lost, Report found, Score score) {
        JPanel content = Theme.panel(new BorderLayout(0, 12));
        content.setPreferredSize(new Dimension(785, 452));
        JPanel scoreCard = Theme.card(new BorderLayout(12, 6), 13);
        JLabel percentage = Theme.heading(match.score() + " %", "h1");
        percentage.setForeground(Theme.ACCENT);
        scoreCard.add(percentage, BorderLayout.WEST);
        JPanel breakdown = Theme.panel(new BorderLayout(0, 4));
        breakdown.add(Theme.heading("Совпадение признаков", "h3"), BorderLayout.NORTH);
        breakdown.add(Theme.muted("Район +" + score.district() + "   ·   Окрас +" + score.color()
                + "   ·   Дата +" + score.date() + " (" + score.daysApart() + " дн.)   ·   Размер +" + score.size()),
                BorderLayout.CENTER);
        if (match.decidedAt() != null) {
            breakdown.add(Theme.muted("Подтверждено " + MatchesPanel.TIMESTAMP.format(match.decidedAt())),
                    BorderLayout.SOUTH);
        }
        scoreCard.add(breakdown, BorderLayout.CENTER);
        content.add(scoreCard, BorderLayout.NORTH);

        JPanel pair = Theme.panel(new GridLayout(1, 2, 12, 0));
        pair.add(ReportDetails.scrollCard(lost));
        pair.add(ReportDetails.scrollCard(found));
        content.add(pair, BorderLayout.CENTER);
        boolean pending = match.status() == MatchStatus.PENDING;
        String[] options = pending ? new String[]{"Подтвердить", "Отклонить", "Закрыть"} : new String[]{"Закрыть"};
        int selected = JOptionPane.showOptionDialog(owner, content, "Сравнение объявлений",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, "Закрыть");
        return switch (pending ? selected : -1) {
            case 0 -> Action.CONFIRM;
            case 1 -> Action.REJECT;
            default -> Action.CLOSE;
        };
    }
}
