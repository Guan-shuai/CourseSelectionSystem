package com.university.course.db;

import com.university.course.dao.DaoFactory;
import com.university.course.dao.PersistenceException;
import com.university.course.dao.UnitOfWork;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.function.Function;

public final class DatabaseManager implements UnitOfWork, AutoCloseable {
    private final String url;

    public DatabaseManager(String url) {
        this.url = url;
        try (Connection connection = DriverManager.getConnection(url + ";create=true")) {
            connection.setAutoCommit(false);
            try {
                Schema.initialize(connection);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    @Override
    public <T> T read(Function<DaoFactory, T> operation) {
        return transaction(false, operation);
    }

    @Override
    public <T> T write(Function<DaoFactory, T> operation) {
        return transaction(true, operation);
    }

    private <T> T transaction(boolean write, Function<DaoFactory, T> operation) {
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            connection.setAutoCommit(false);
            try {
                // Always lock the catalogue first so timetable reads and enrollment writes agree on lock order.
                try (var statement = connection.createStatement()) {
                    String mode = write ? "EXCLUSIVE" : "SHARE";
                    statement.executeUpdate("LOCK TABLE COURSES IN " + mode + " MODE");
                }
                T result = operation.apply(DaoFactory.forConnection(connection));
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    private static void rollback(Connection connection, Exception original) {
        try {
            connection.rollback();
        } catch (SQLException failure) {
            original.addSuppressed(failure);
        }
    }

    @Override
    public void close() {
        try {
            DriverManager.getConnection(url + ";shutdown=true").close();
        } catch (SQLException exception) {
            if (!"08006".equals(exception.getSQLState())) {
                throw new PersistenceException(exception);
            }
        }
    }
}
