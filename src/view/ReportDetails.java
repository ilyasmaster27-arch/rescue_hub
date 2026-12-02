package view;

import model.Report;
import model.ReportDraft;
import model.ReportStatus;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;

public final class ReportDetails {
    public enum Action { EDIT, SEARCH, ARCHIVE, CLOSE }

    private ReportDetails() {}

    public static Action open(JFrame owner, Report report) {
        JScrollPane details = scrollCard(report);
        details.setPreferredSize(new Dimension(470, 380));
        boolean active = report.status() == ReportStatus.OPEN;
        String[] options = active
                ? new String[]{"Изменить", "Найти совпадения", "Архивировать", "Закрыть"}
                : new String[]{"Закрыть"};
        int selected = JOptionPane.showOptionDialog(owner, details, "Объявление №" + report.id(),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, "Закрыть");
        return switch (active ? selected : -1) {
            case 0 -> Action.EDIT;
            case 1 -> Action.SEARCH;
            case 2 -> Action.ARCHIVE;
            default -> Action.CLOSE;
        };
    }

    static JScrollPane scrollCard(Report report) {
        ReportDraft draft = report.details();
        JPanel card = new DetailsCard();
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        add(stack, Theme.heading(draft.kind() + " · №" + report.id(), "h2"), 8);
        add(stack, Theme.muted(report.status().toString()), 14);
        var photo = PhotoIcons.preview(draft.photo(), 300, 176);
        if (photo != null) {
            add(stack, new JLabel(photo), 14);
        }
        JPanel fields = Theme.panel(new GridLayout(0, 2, 8, 7));
        field(fields, "Вид", draft.species());
        field(fields, "Размер", draft.size());
        field(fields, "Окрас", draft.color());
        field(fields, "Район", draft.district());
        field(fields, "Дата происшествия", ReportsPanel.DATE.format(draft.eventDate()));
        field(fields, "Добавлено", MatchesPanel.TIMESTAMP.format(report.createdAt()));
        add(stack, fields, 14);
        add(stack, Theme.muted("Описание"), 4);
        add(stack, text(draft.description()), 12);
        add(stack, Theme.muted("Контакт"), 4);
        add(stack, text(draft.contact()), 0);
        card.add(stack, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(card);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private static void field(JPanel fields, String label, Object value) {
        fields.add(Theme.muted(label));
        fields.add(new JLabel(value.toString()));
    }

    private static JTextArea text(String value) {
        JTextArea text = new JTextArea(value);
        text.setFont(new JLabel().getFont());
        text.setForeground(Theme.INK);
        text.setBorder(BorderFactory.createEmptyBorder());
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setCaretPosition(0);
        return text;
    }

    private static void add(JPanel stack, JComponent component, int gap) {
        component.setAlignmentX(0);
        stack.add(component);
        if (gap > 0) {
            stack.add(Box.createVerticalStrut(gap));
        }
    }

    private static final class DetailsCard extends JPanel implements Scrollable {
        private DetailsCard() {
            super(new BorderLayout());
            Theme.styleCard(this, 16);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, visible.height - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
