package repository;

import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class SQLiteConnection {
    private final Path path;

    public SQLiteConnection(Path path) {
        this.path = path.toAbsolutePath().normalize();
    }

    public Connection open() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5_000);
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        return DriverManager.getConnection("jdbc:sqlite:" + path, config.toProperties());
    }

    public void initialize() throws IOException, SQLException {
        Files.createDirectories(path.getParent());
        try (Connection connection = open()) {
            executeScript(connection, "/schema.sql");
        }
    }

    public void executeScript(Connection connection, String resource) throws IOException, SQLException {
        try (InputStream stream = SQLiteConnection.class.getResourceAsStream(resource);
             Statement statement = connection.createStatement()) {
            if (stream == null) {
                throw new IOException("Не найден файл " + resource);
            }
            // The bundled scripts contain plain statements and no semicolons inside values.
            String sql = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String command : sql.split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        }
    }
}
