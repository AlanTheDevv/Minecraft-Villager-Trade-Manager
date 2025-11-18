package com.alan.VillagerTradeManager.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;

public class SQLiteDatabaseProvider implements DatabaseProvider {
    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC driver not found", e);
        }
    }

    private final String connectionString;
    private HikariDataSource dataSource;

    public SQLiteDatabaseProvider(DatabaseConfig config) {
        this.connectionString = "jdbc:sqlite:" + config.getSqliteConfig().getFile();
        initializeDataSource(config.getConnectionPoolConfig());
    }

    private void initializeDataSource(DatabaseConfig.ConnectionPoolConfig poolConfig) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(connectionString);
        config.setDriverClassName("org.sqlite.JDBC");
        config.setMaximumPoolSize(poolConfig.getMaximumPoolSize());
        config.setMinimumIdle(poolConfig.getMinimumIdle());
        config.setConnectionTimeout(poolConfig.getConnectionTimeout());
        config.setIdleTimeout(poolConfig.getIdleTimeout());
        config.setMaxLifetime(poolConfig.getMaxLifetime());
        config.setConnectionTestQuery("SELECT 1");
        config.setPoolName(poolConfig.getPoolName() + "_SQLite");

        // SQLite-specific optimizations
        config.addDataSourceProperty("PRAGMA journal_mode", "WAL");
        config.addDataSourceProperty("PRAGMA synchronous", "NORMAL");
        config.addDataSourceProperty("PRAGMA cache_size", "1000");
        config.addDataSourceProperty("PRAGMA temp_store", "memory");

        this.dataSource = new HikariDataSource(config);
    }

    @Override
    public DatabaseType getType() {
        return DatabaseType.SQLITE;
    }

    @Override
    public CompletableFuture<Connection> getConnection() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return dataSource.getConnection();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to get SQLite connection from pool", e);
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
        return DatabaseCapabilities.sqlite();
    }
}

