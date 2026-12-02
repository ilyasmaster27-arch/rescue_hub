package view;

import com.formdev.flatlaf.FlatClientProperties;
import model.Report;
import service.MatchService.Snapshot;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class MainFrame extends JFrame {
    public enum Page {
        DASHBOARD("Сводка", "Сводка центра", Glyph.DASHBOARD),
        REPORTS("Объявления", "Каталог объявлений", Glyph.REPORTS),
        MATCHES("Совпадения", "Проверка совпадений", Glyph.SEARCH),
        HISTORY("История", "История завершённых пар", Glyph.HISTORY);

        private final String navLabel;
        private final String title;
        private final Glyph icon;

        Page(String navLabel, String title, Glyph icon) {
            this.navLabel = navLabel;
            this.title = title;
            this.icon = icon;
        }
    }

    private final CardLayout layout = new CardLayout();
    private final JPanel pages = Theme.panel(layout);
    private final JLabel title = Theme.heading("", "h1");
    private final JLabel status = Theme.muted("Загрузка данных…");
    private final JProgressBar progress = new JProgressBar();
    private final JButton create = Theme.primary("Новое объявление");
    private final JButton retryLoad = Theme.button("Повторить загрузку");
    private final Map<Page, JToggleButton> navigation = new EnumMap<>(Page.class);
    private final ReportsPanel reports = new ReportsPanel();
    private final MatchesPanel matches = new MatchesPanel(false);
    private final MatchesPanel history = new MatchesPanel(true);
    private final DashboardPanel dashboard = new DashboardPanel(
            () -> showPage(Page.REPORTS), () -> showPage(Page.MATCHES), reports::open);
    private Map<Long, Report> reportIndex = Map.of();
    private boolean loaded;

    public MainFrame() {
        super("RESCUE HUB — поиск потерянных животных");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 760);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        JPanel app = new JPanel(new BorderLayout());
        setContentPane(app);
        app.add(sidebar(), BorderLayout.WEST);

        JPanel content = Theme.panel(new BorderLayout(0, 16));
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 14, 24));
        JPanel header = Theme.panel(new BorderLayout(12, 0));
        create.setIcon(Glyph.PLUS.icon(Theme.SURFACE));
        create.setIconTextGap(8);
        header.add(title, BorderLayout.CENTER);
        header.add(create, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        pages.add(dashboard, Page.DASHBOARD.name());
        pages.add(reports, Page.REPORTS.name());
        pages.add(matches, Page.MATCHES.name());
        pages.add(history, Page.HISTORY.name());
        content.add(pages, BorderLayout.CENTER);

        JPanel footer = Theme.panel(new BorderLayout(12, 0));
        status.getAccessibleContext().setAccessibleName("Состояние операции");
        footer.add(status, BorderLayout.CENTER);
        progress.setPreferredSize(new Dimension(96, 6));
        progress.setVisible(false);
        JPanel progressHolder = Theme.panel(new FlowLayout(FlowLayout.TRAILING, 0, 6));
        progressHolder.add(progress);
        progressHolder.add(retryLoad);
        footer.add(progressHolder, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);
        app.add(content, BorderLayout.CENTER);
        showPage(Page.DASHBOARD);
        setBusy(false, "Загрузка данных…");
    }

    private JPanel sidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 22));
        sidebar.setBackground(Theme.SURFACE);
        sidebar.setPreferredSize(new Dimension(206, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE),
                BorderFactory.createEmptyBorder(22, 16, 14, 16)));

        JPanel brand = Theme.panel(new BorderLayout(9, 0));
        JPanel brandText = Theme.panel(new BorderLayout(0, 2));
        JLabel name = Theme.heading("RESCUE HUB", "h3");
        name.setForeground(Theme.ACCENT);
        brandText.add(name, BorderLayout.NORTH);
        brandText.add(Theme.muted("Волонтёрский центр"), BorderLayout.SOUTH);
        brand.add(Theme.iconTile(Glyph.PAW), BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        ButtonGroup group = new ButtonGroup();
        for (Page page : Page.values()) {
            JToggleButton link = new JToggleButton(page.navLabel);
            link.setIcon(page.icon.icon(Theme.MUTED));
            link.setSelectedIcon(page.icon.icon(Theme.ACCENT));
            link.setIconTextGap(10);
            link.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));
            link.setPreferredSize(new Dimension(155, 39));
            link.setHorizontalAlignment(SwingConstants.LEADING);
            link.setMargin(new Insets(0, 12, 0, 12));
            link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            link.putClientProperty(FlatClientProperties.STYLE,
                    "background: #FFFFFF; foreground: #172823; hoverBackground: #EDF4F0;"
                            + " selectedBackground: #DDF1E9; selectedForeground: #125844");
            link.setBorderPainted(false);
            link.addActionListener(event -> showPage(page));
            group.add(link);
            menu.add(link);
            menu.add(Box.createVerticalStrut(5));
            navigation.put(page, link);
        }
        sidebar.add(menu, BorderLayout.CENTER);
        return sidebar;
    }

    public ReportsPanel reports() {
        return reports;
    }

    public MatchesPanel matches() {
        return matches;
    }

    public MatchesPanel history() {
        return history;
    }

    public Report report(long id) {
        return reportIndex.get(id);
    }

    public void onCreate(Runnable action) {
        create.addActionListener(event -> action.run());
    }

    public void showPage(Page page) {
        layout.show(pages, page.name());
        navigation.get(page).setSelected(true);
        title.setText(page.title);
    }

    public boolean confirm(String title, String message, String action) {
        return JOptionPane.showOptionDialog(this, message, title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, new String[]{action, "Отмена"}, "Отмена") == 0;
    }

    public void display(Snapshot snapshot) {
        reportIndex = snapshot.reports().stream().collect(Collectors.toUnmodifiableMap(Report::id, Function.identity()));
        dashboard.display(snapshot);
        reports.display(snapshot.reports());
        matches.display(snapshot.pending(), reportIndex);
        history.display(snapshot.history(), reportIndex);
        loaded = true;
    }

    public void setBusy(boolean busy, String message) {
        status.setForeground(Theme.MUTED);
        status.setText(message);
        status.setToolTipText(null);
        progress.setVisible(busy);
        progress.setIndeterminate(busy);
        create.setEnabled(loaded && !busy);
        retryLoad.setVisible(false);
        reports.setBusy(busy);
        matches.setBusy(busy);
        history.setBusy(busy);
        dashboard.setBusy(busy);
    }

    public void showError(String message) {
        status.setForeground(Theme.ERROR);
        status.setText(message);
        status.setToolTipText(message);
    }

    public void showLoadFailure(Runnable retry) {
        showError("Не удалось загрузить данные.");
        retryLoad.setAction(new AbstractAction("Повторить загрузку") {
            @Override
            public void actionPerformed(ActionEvent event) {
                retry.run();
            }
        });
        retryLoad.setVisible(true);
        if (!loaded) {
            reports.showLoadFailure();
            matches.showLoadFailure();
            history.showLoadFailure();
        }
    }
}
