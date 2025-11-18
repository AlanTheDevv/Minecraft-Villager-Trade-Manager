package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;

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
    private HikariDataSource dataSource;

    public PostgreSQLDatabaseProvider(DatabaseConfig config) {
        DatabaseConfig.PostgreSQLConfig pgConfig = config.getPostgreSQLConfig();
        this.connectionString = pgConfig.getConnectionString();
        this.username = pgConfig.getUsername();
        this.password = pgConfig.getPassword();
        initializeDataSource(config.getConnectionPoolConfig());
    }

    private void initializeDataSource(DatabaseConfig.ConnectionPoolConfig poolConfig) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(connectionString);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(poolConfig.getMaximumPoolSize());
        config.setMinimumIdle(poolConfig.getMinimumIdle());
        config.setConnectionTimeout(poolConfig.getConnectionTimeout());
        config.setIdleTimeout(poolConfig.getIdleTimeout());
        config.setMaxLifetime(poolConfig.getMaxLifetime());
        config.setConnectionTestQuery("SELECT 1");
        config.setPoolName(poolConfig.getPoolName() + "_PostgreSQL");

        // PostgreSQL-specific settings
        config.addDataSourceProperty("statement_timeout", "30000");
        config.addDataSourceProperty("idle_in_transaction_session_timeout", "30000");

        this.dataSource = new HikariDataSource(config);
    }

    @Override
    public DatabaseType getType() {
        return DatabaseType.POSTGRESQL;
    }

    @Override
    public CompletableFuture<Connection> getConnection() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return dataSource.getConnection();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to get PostgreSQL connection from pool", e);
            }
        });
    }

    @Override
    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public String getConnectionString() {
        return connectionString;
    }

    @Override
    public CompletableFuture<Boolean> testConnection() {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection()) {
                return conn.isValid(5);
            } catch (SQLException e) {
                return false;
            }
        });
    }

    @Override
    public DatabaseCapabilities getCapabilities() {
        return DatabaseCapabilities.postgresql();
    }
}

