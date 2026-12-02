package controller;

import service.MatchService;
import service.ReportService;
import view.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class UiTasks {
    private final MainFrame frame;
    private final ReportService reports;
    private final MatchService matches;
    private final boolean seed;
    private boolean initialized;
    private boolean busy;

    public UiTasks(MainFrame frame, ReportService reports, MatchService matches, boolean seed) {
        this.frame = frame;
        this.reports = reports;
        this.matches = matches;
        this.seed = seed;
    }

    public void reload() {
        reload("", () -> {});
    }

    void reload(String successMessage, Runnable showResult) {
        boolean initialize = !initialized;
        run("Загрузка данных…", () -> {
            if (initialize) {
                reports.initialize(seed);
            }
            return matches.snapshot();
        }, snapshot -> {
            initialized = true;
            frame.display(snapshot);
            frame.setBusy(false, successMessage);
            showResult.run();
        }, error -> frame.showLoadFailure(() -> reload(successMessage, showResult)));
    }

    <T> void run(String message, Callable<T> background, Consumer<T> success) {
        run(message, background, success, error -> JOptionPane.showMessageDialog(
                frame, error, "Операция не выполнена", JOptionPane.ERROR_MESSAGE));
    }

    <T> void run(String message, Callable<T> background, Consumer<T> success, Consumer<String> failure) {
        if (busy) {
            return;
        }
        busy = true;
        frame.setBusy(true, message);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return background.call();
            }

            @Override
            protected void done() {
                busy = false;
                frame.setBusy(false, "Готово.");
                try {
                    success.accept(get());
                } catch (ExecutionException exception) {
                    fail(exception.getCause(), failure);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    fail(exception, failure);
                }
            }
        }.execute();
    }

    private void fail(Throwable error, Consumer<String> failure) {
        String message;
        if (error instanceof IllegalArgumentException || error instanceof IllegalStateException) {
            message = error.getMessage();
        } else {
            System.getLogger(UiTasks.class.getName()).log(System.Logger.Level.WARNING, "Ошибка операции", error);
            message = "Не удалось выполнить операцию. Проверьте доступ к файлу базы и повторите попытку.";
        }
        frame.showError(message);
        failure.accept(message);
    }
}
