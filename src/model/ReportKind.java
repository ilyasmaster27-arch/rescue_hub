package model;

public enum ReportKind {
    LOST("Потерялся(ась)"), FOUND("Найден(а)");

    private final String label;

    ReportKind(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
