package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

public class PostgreSQLDatabaseProvider implements DatabaseProvider {
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL JDBC driver not found", e);
        }
    }

    private final String connectionString;
    private final String username;
    private final String password;
    private volatile Connection connection;
    private final ReentrantLock connectionLock = new ReentrantLock();

    public PostgreSQLDatabaseProvider(DatabaseConfig.PostgreSQLConfig config) {
        this.connectionString = config.getConnectionString();
        this.username = config.getUsername();
        this.password = config.getPassword();
    }

    @Override
    public DatabaseType getType() {
        return DatabaseType.POSTGRESQL;
    }

    @Override
    public CompletableFuture<Connection> getConnection() {
        return CompletableFuture.supplyAsync(this::createConnection);
    }

    private Connection createConnection() {
        connectionLock.lock();
        try {
            if (connection != null && isConnectionValid(connection)) {
                return connection;
            }
            closeConnection();
            connection = DriverManager.getConnection(connectionString, username, password);
            configureConnection(connection);
            return connection;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create PostgreSQL connection", e);
        } finally {
            connectionLock.unlock();
        }
    }

    private boolean isConnectionValid(Connection conn) {
        try {
            return conn != null && !conn.isClosed() && conn.isValid(5);
        } catch (SQLException e) {
            return false;
        }
    }

    private void configureConnection(Connection conn) throws SQLException {
        conn.setAutoCommit(true);
        try (var stmt = conn.createStatement()) {
            stmt.execute("SET statement_timeout = '30000'");
            stmt.execute("SET idle_in_transaction_session_timeout = '30000'");
        }
    }

    @Override
    public boolean isConnected() {
        connectionLock.lock();
        try {
            return isConnectionValid(connection);
        } finally {
            connectionLock.unlock();
        }
    }

    @Override
    public void close() {
        connectionLock.lock();
        try {
            closeConnection();
        } finally {
            connectionLock.unlock();
        }
    }

    private void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
            }
            connection = null;
        }
    }

    @Override
    public String getConnectionString() {
        return connectionString;
    }

    @Override
    public CompletableFuture<Boolean> testConnection() {
        return getConnection().thenApply(this::isConnectionValid).exceptionally(t -> false);
    }

    @Override
    public DatabaseCapabilities getCapabilities() {
        return DatabaseCapabilities.postgresql();
    }
}

