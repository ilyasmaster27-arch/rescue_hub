package service;

import repository.SQLiteConnection;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

final class Transactions {
    private Transactions() {}

    @FunctionalInterface
    interface Work<T> {
        T execute(Connection connection) throws SQLException, IOException;
    }

    static <T> T run(SQLiteConnection database, Work<T> work) throws SQLException, IOException {
        try (Connection connection = database.open()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | IOException | RuntimeException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        }
    }
}
