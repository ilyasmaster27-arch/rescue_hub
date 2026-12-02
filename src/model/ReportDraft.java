package model;

import java.time.LocalDate;

public record ReportDraft(ReportKind kind, Species species, Size size, Color color,
                          District district, LocalDate eventDate, String description, String contact, ReportPhoto photo) {
    public ReportDraft(ReportKind kind, Species species, Size size, Color color, District district,
                       LocalDate eventDate, String description, String contact) {
        this(kind, species, size, color, district, eventDate, description, contact, null);
    }

    public enum Species {
        DOG("Собака"), CAT("Кошка"), OTHER("Другое");

        private final String label;

        Species(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Size {
        SMALL("Малый"), MEDIUM("Средний"), LARGE("Крупный");

        private final String label;

        Size(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Color {
        BLACK("Чёрный"), WHITE("Белый"), GRAY("Серый"), BROWN("Коричневый"),
        MIXED("Смешанный"), OTHER("Другой");

        private final String label;

        Color(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum District {
        CENTRAL("Центральный"), NORTH("Северный"), SOUTH("Южный"), EAST("Восточный"), WEST("Западный");

        private final String label;

        District(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
