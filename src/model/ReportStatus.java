package model;

public enum ReportStatus {
    OPEN("Активное"), RESOLVED("Завершено"), ARCHIVED("В архиве");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
