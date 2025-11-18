package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;

import java.sql.Connection;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    private final Plugin plugin;
    private DatabaseConfig config;
    private DatabaseProvider provider;
    private boolean initialized = false;

    public DatabaseManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public void initialize(ConfigurationSection databaseConfig) throws DatabaseException {
        if (initialized) {
            throw new DatabaseException("Database manager is already initialized");
        }
        try {
            this.config = new DatabaseConfig(databaseConfig);
            this.config.validate();
            this.provider = createProvider();

            boolean connectionTest = provider.testConnection().join();
            if (!connectionTest) {
                throw new DatabaseException("Failed to establish database connection during initialization");
            }

            this.initialized = true;
            if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                plugin.getLogger().info("Database manager initialized successfully with " + provider.getType().getDisplayName() + " provider");
            }
        } catch (DatabaseException e) {
            throw e;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to initialize database manager: " + e.getMessage());
            throw new DatabaseException("Database initialization failed", e);
        }
    }

    private DatabaseProvider createProvider() throws DatabaseException {
        switch (config.getType()) {
            case SQLITE:
                return new SQLiteDatabaseProvider(config);
            case SUPABASE:
                return new SupabaseDatabaseProvider(config.getSupabaseConfig());
            case POSTGRESQL:
                return new PostgreSQLDatabaseProvider(config);
            default:
                throw new DatabaseException("Unsupported database type: " + config.getType());
        }
    }

    public CompletableFuture<Connection> getConnection() {
        checkInitialized();
        return provider.getConnection();
    }

    public boolean isConnected() {
        return initialized && provider != null && provider.isConnected();
    }

    public DatabaseType getDatabaseType() {
        checkInitialized();
        return provider.getType();
    }

    public DatabaseCapabilities getCapabilities() {
        checkInitialized();
        return provider.getCapabilities();
    }

    public CompletableFuture<Boolean> testConnection() {
        checkInitialized();
        return provider.testConnection();
    }

    public String getConnectionString() {
        checkInitialized();
        return provider.getConnectionString();
    }

    public void shutdown() {
        if (provider != null) {
            provider.close();
        }
        initialized = false;
    }

    public DatabaseProvider getProvider() {
        checkInitialized();
        return provider;
    }

    private void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("Database manager is not initialized. Call initialize() first.");
        }
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    public boolean isInitialized() {
        return initialized;
    }
}

