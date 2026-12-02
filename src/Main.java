import controller.MatchController;
import controller.ReportController;
import controller.UiTasks;
import repository.MatchRepository;
import repository.ReportRepository;
import repository.SQLiteConnection;
import service.MatchScorer;
import service.MatchService;
import service.ReportService;
import view.MainFrame;
import view.Theme;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.util.Arrays;

public final class Main {
    public static void main(String[] args) {
        boolean seed = Arrays.asList(args).contains("--seed");
        Path path = Path.of(System.getProperty("rescue.db", "data/rescue-hub.db"));
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            SQLiteConnection database = new SQLiteConnection(path);
            ReportRepository reports = new ReportRepository();
            MatchRepository matches = new MatchRepository();
            MatchScorer scorer = new MatchScorer();
            MatchService matchService = new MatchService(database, reports, matches, scorer);
            ReportService reportService = new ReportService(database, reports, matches, matchService);

            MainFrame frame = new MainFrame();
            UiTasks tasks = new UiTasks(frame, reportService, matchService, seed);
            MatchController matchController = new MatchController(frame, tasks, matchService, scorer);
            new ReportController(frame, tasks, reportService, matchController);
            frame.setVisible(true);
            tasks.reload();
        });
    }
}
