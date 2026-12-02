package view;

import com.formdev.flatlaf.FlatClientProperties;
import model.Report;
import model.ReportDraft.District;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportStatus;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class ReportsPanel extends JPanel {
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu");

    private final JTextField search = new JTextField();
    private final JComboBox<Object> district = filter("Все районы", District.values());
    private final JComboBox<Object> species = filter("Все виды", Species.values());
    private final JComboBox<Object> status = filter("Все статусы", ReportStatus.values());
    private final JComboBox<String> sort = new JComboBox<>(new String[]{"Сначала новые", "Сначала старые"});
    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton details = Theme.button("Открыть объявление");
    private final JLabel count = Theme.muted("");
    private final RecordList<Report> lost;
    private final RecordList<Report> found;
    private List<Report> reports = List.of();
    private Consumer<Report> openReport = report -> {};
    private boolean busy;
    private boolean loaded;

    ReportsPanel() {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        String[] columns = {"Фото", "№", "Вид", "Окрас", "Район", "Дата происшествия", "Статус"};
        lost = new RecordList<>(columns, ReportsPanel::cell, this::openSelected);
        found = new RecordList<>(columns, ReportsPanel::cell, this::openSelected);
        for (RecordList<Report> list : List.of(lost, found)) {
            list.setColumnWidths(59, 40, 86, 102, 112, 160, 105);
            list.stylePhotoColumn(0, true);
            list.styleStatusColumn(6);
        }
        lost.onSelection(event -> updateActions());
        found.onSelection(event -> updateActions());
        tabs.addTab("Потерялись", lost);
        tabs.addTab("Найдены", found);
        tabs.addChangeListener(event -> updateActions());

        search.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Поиск по описанию");
        search.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Glyph.SEARCH.icon(Theme.MUTED));
        search.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        search.getAccessibleContext().setAccessibleName("Поиск по описанию");
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilters(); }
        });
        JPanel filters = Theme.card(new GridLayout(2, 1, 0, 9), 12);
        filters.add(search);
        JPanel selects = Theme.panel(new GridLayout(1, 4, 8, 0));
        addFilter(selects, district, "Район");
        addFilter(selects, species, "Вид");
        addFilter(selects, status, "Статус");
        addFilter(selects, sort, "Сортировка по дате");
        filters.add(selects);

        JPanel footer = Theme.panel(new BorderLayout());
        footer.add(count, BorderLayout.WEST);
        JPanel actions = Theme.panel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        details.addActionListener(event -> openSelected());
        actions.add(details);
        footer.add(actions, BorderLayout.EAST);
        add(filters, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        updateActions();
    }

    public void onOpen(Consumer<Report> action) {
        openReport = action;
    }

    void open(Report report) {
        if (!busy) {
            openReport.accept(report);
        }
    }

    void display(List<Report> reports) {
        this.reports = reports;
        loaded = true;
        applyFilters();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateActions();
    }

    void showLoadFailure() {
        String message = "Не удалось загрузить объявления.";
        lost.showRows(List.of(), message);
        found.showRows(List.of(), message);
    }

    private void addFilter(JPanel panel, JComboBox<?> combo, String accessibleName) {
        combo.getAccessibleContext().setAccessibleName(accessibleName);
        combo.addActionListener(event -> applyFilters());
        panel.add(combo);
    }

    private void applyFilters() {
        if (!loaded) {
            return;
        }
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        Comparator<Report> byDate = Comparator.comparing(report -> report.details().eventDate());
        if (sort.getSelectedIndex() == 0) {
            byDate = byDate.reversed();
        }
        List<Report> visible = reports.stream()
                .filter(report -> report.details().description().toLowerCase(Locale.ROOT).contains(query))
                .filter(report -> district.getSelectedIndex() == 0 || district.getSelectedItem() == report.details().district())
                .filter(report -> species.getSelectedIndex() == 0 || species.getSelectedItem() == report.details().species())
                .filter(report -> status.getSelectedIndex() == 0 || status.getSelectedItem() == report.status())
                .sorted(byDate.thenComparingLong(Report::id)).toList();
        lost.showRows(visible.stream().filter(report -> report.details().kind() == ReportKind.LOST).toList(),
                "Нет объявлений о пропаже по выбранным условиям.");
        found.showRows(visible.stream().filter(report -> report.details().kind() == ReportKind.FOUND).toList(),
                "Нет объявлений о находке по выбранным условиям.");
        updateActions();
    }

    private RecordList<Report> current() {
        return tabs.getSelectedIndex() == 0 ? lost : found;
    }

    private void updateActions() {
        details.setEnabled(!busy && current().selected().isPresent());
        count.setText(current().selected().map(report -> "Выбрано объявление №" + report.id()).orElse(""));
    }

    private void openSelected() {
        current().selected().ifPresent(this::open);
    }

    private static JComboBox<Object> filter(String all, Object[] options) {
        JComboBox<Object> combo = new JComboBox<>();
        combo.addItem(all);
        for (Object value : options) {
            combo.addItem(value);
        }
        return combo;
    }

    private static Object cell(Report report, int column) {
        return switch (column) {
            case 0 -> new RecordList.PhotoCell(report.details().photo(), "");
            case 1 -> report.id();
            case 2 -> report.details().species();
            case 3 -> report.details().color();
            case 4 -> report.details().district();
            case 5 -> DATE.format(report.details().eventDate());
            default -> report.status();
        };
    }
}
