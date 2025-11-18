package com.alan.VillagerTradeManager.database;

import org.bukkit.configuration.ConfigurationSection;


public class DatabaseConfig {

    private final DatabaseType type;
    private final SQLiteConfig sqliteConfig;
    private final SupabaseConfig supabaseConfig;
    private final PostgreSQLConfig postgresqlConfig;
    private final ConnectionPoolConfig connectionPoolConfig;

    public DatabaseConfig(ConfigurationSection config) throws DatabaseException {
        String typeString = config.getString("type", "sqlite").toLowerCase();
        try {
            this.type = DatabaseType.valueOf(typeString.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DatabaseException("Invalid database type: " + typeString +
                ". Supported types: sqlite, supabase, postgresql");
        }
        this.connectionPoolConfig = new ConnectionPoolConfig(config.getConfigurationSection("connection_pool"));

        switch (type) {
            case SQLITE:
                this.sqliteConfig = new SQLiteConfig(config.getConfigurationSection("sqlite"));
                this.supabaseConfig = null;
                this.postgresqlConfig = null;
                break;
            case SUPABASE:
                this.supabaseConfig = new SupabaseConfig(config.getConfigurationSection("supabase"));
                this.sqliteConfig = null;
                this.postgresqlConfig = null;
                break;
            case POSTGRESQL:
                this.postgresqlConfig = new PostgreSQLConfig(config.getConfigurationSection("postgresql"));
                this.sqliteConfig = null;
                this.supabaseConfig = null;
                break;
            default:
                throw new DatabaseException("Unsupported database type: " + type);
        }
    }

    public DatabaseType getType() {
        return type;
    }

    public SQLiteConfig getSqliteConfig() {
        return sqliteConfig;
    }

    public SupabaseConfig getSupabaseConfig() {
        return supabaseConfig;
    }

    public PostgreSQLConfig getPostgreSQLConfig() {
        return postgresqlConfig;
    }

    public ConnectionPoolConfig getConnectionPoolConfig() {
        return connectionPoolConfig;
    }

    
    public void validate() throws DatabaseException {
        if (connectionPoolConfig != null) {
            connectionPoolConfig.validate();
        }

        switch (type) {
            case SQLITE:
                if (sqliteConfig != null) {
                    sqliteConfig.validate();
                }
                break;
            case SUPABASE:
                if (supabaseConfig != null) {
                    supabaseConfig.validate();
                }
                break;
            case POSTGRESQL:
                if (postgresqlConfig != null) {
                    postgresqlConfig.validate();
                }
                break;
        }
    }
    public static class SQLiteConfig {
        private final String file;
        public SQLiteConfig(ConfigurationSection config) {
            if (config == null) {
                this.file = "plugins/VillagerTradeManager/villager_data.db";
            } else {
                this.file = config.getString("file", "plugins/VillagerTradeManager/villager_data.db");
            }
        }

        public String getFile() {
            return file;
        }

        public void validate() throws DatabaseException {
            if (file == null || file.trim().isEmpty()) {
                throw new DatabaseException("SQLite database file path cannot be empty");
            }
        }
    }

    
    public static class SupabaseConfig {
        private final String url;
        private final String apiKey;
        private final String serviceKey;
        private final String schema;
        public SupabaseConfig(ConfigurationSection config) throws DatabaseException {
            if (config == null) {
                throw new DatabaseException("Supabase configuration section is required when using supabase database type");
            }
            this.url = config.getString("url");
            this.apiKey = config.getString("apiKey");
            this.serviceKey = config.getString("serviceKey");
            this.schema = config.getString("schema", "public");
        }

        public String getUrl() {
            return url;
        }

        public String getApiKey() {
            return apiKey;
        }

        public String getServiceKey() {
            return serviceKey;
        }

        public String getSchema() {
            return schema;
        }

        public void validate() throws DatabaseException {
            if (url == null || url.trim().isEmpty()) {
                throw new DatabaseException("Supabase URL is required");
            }
            if (!url.startsWith("https://")) {
                throw new DatabaseException("Supabase URL must use HTTPS");
            }
            if (apiKey == null || apiKey.trim().isEmpty()) {
                throw new DatabaseException("Supabase API key is required");
            }
            if (serviceKey == null || serviceKey.trim().isEmpty()) {
                throw new DatabaseException("Supabase service key is required");
            }
            if (schema == null || schema.trim().isEmpty()) {
                throw new DatabaseException("Supabase schema cannot be empty");
            }
        }
    }

    
    public static class PostgreSQLConfig {
        private final String host;
        private final int port;
        private final String database;
        private final String username;
        private final String password;

        public PostgreSQLConfig(ConfigurationSection config) throws DatabaseException {
            if (config == null) {
                throw new DatabaseException("PostgreSQL configuration section is required when using postgresql database type");
            }

            this.host = config.getString("host");
            this.port = config.getInt("port", 5432);
            this.database = config.getString("database");
            this.username = config.getString("username");
            this.password = config.getString("password");
        }

        public String getHost() {
            return host;
        }

        public int getPort() {
            return port;
        }

        public String getDatabase() {
            return database;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }

        public String getConnectionString() {
            return "jdbc:postgresql://" + host + ":" + port + "/" + database;
        }

        public void validate() throws DatabaseException {
            if (host == null || host.trim().isEmpty()) {
                throw new DatabaseException("PostgreSQL host is required");
            }
            if (port <= 0 || port > 65535) {
                throw new DatabaseException("PostgreSQL port must be between 1 and 65535");
            }
            if (database == null || database.trim().isEmpty()) {
                throw new DatabaseException("PostgreSQL database name is required");
            }
            if (username == null || username.trim().isEmpty()) {
                throw new DatabaseException("PostgreSQL username is required");
            }
            if (password == null) {
                throw new DatabaseException("PostgreSQL password is required");
            }
        }
    }

    public static class ConnectionPoolConfig {
        private final int maximumPoolSize;
        private final int minimumIdle;
        private final long connectionTimeout;
        private final long idleTimeout;
        private final long maxLifetime;
        private final String poolName;

        public ConnectionPoolConfig(ConfigurationSection config) {
            if (config == null) {
                // Default values
                this.maximumPoolSize = 10;
                this.minimumIdle = 2;
                this.connectionTimeout = 30000;
                this.idleTimeout = 600000;
                this.maxLifetime = 1800000;
                this.poolName = "VillagerTradeManagerPool";
            } else {
                this.maximumPoolSize = config.getInt("maximum_pool_size", 10);
                this.minimumIdle = config.getInt("minimum_idle", 2);
                this.connectionTimeout = config.getLong("connection_timeout", 30000);
                this.idleTimeout = config.getLong("idle_timeout", 600000);
                this.maxLifetime = config.getLong("max_lifetime", 1800000);
                this.poolName = config.getString("pool_name", "VillagerTradeManagerPool");
            }
        }

        public int getMaximumPoolSize() { return maximumPoolSize; }
        public int getMinimumIdle() { return minimumIdle; }
        public long getConnectionTimeout() { return connectionTimeout; }
        public long getIdleTimeout() { return idleTimeout; }
        public long getMaxLifetime() { return maxLifetime; }
        public String getPoolName() { return poolName; }

        public void validate() throws DatabaseException {
            if (maximumPoolSize <= 0) {
                throw new DatabaseException("Maximum pool size must be positive");
            }
            if (minimumIdle < 0) {
                throw new DatabaseException("Minimum idle cannot be negative");
            }
            if (minimumIdle > maximumPoolSize) {
                throw new DatabaseException("Minimum idle cannot be greater than maximum pool size");
            }
            if (connectionTimeout <= 0) {
                throw new DatabaseException("Connection timeout must be positive");
            }
            if (idleTimeout <= 0) {
                throw new DatabaseException("Idle timeout must be positive");
            }
            if (maxLifetime <= 0) {
                throw new DatabaseException("Max lifetime must be positive");
            }
        }
    }
}

