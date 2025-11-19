package com.alan.VillagerTradeManager;

import com.alan.VillagerTradeManager.commands.VillagerTradeCommand;
import com.alan.VillagerTradeManager.database.*;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.listeners.CustomEventListener;
import com.alan.VillagerTradeManager.listeners.VillagerTradeListener;
import com.alan.VillagerTradeManager.metrics.HealthCheckService;
import com.alan.VillagerTradeManager.metrics.MetricsEndpoint;
import com.alan.VillagerTradeManager.metrics.MetricsService;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import com.alan.VillagerTradeManager.services.TradeService;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.StockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.DatabaseService;
import com.alan.VillagerTradeManager.services.DynamicTradeStorageService;
import com.alan.VillagerTradeManager.services.TradeCompletionService;
import com.alan.VillagerTradeManager.services.PerformanceMonitorService;
import com.alan.VillagerTradeManager.services.VillagerLevelService;
import com.alan.VillagerTradeManager.services.ReputationService;
import com.alan.VillagerTradeManager.services.TradeEnhancementService;
import com.alan.VillagerTradeManager.hooks.TradeHookManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class VillagerTradeManager extends JavaPlugin {

    private PlatformService platformService;
    private TaskScheduler taskScheduler;
    private DatabaseManager databaseManager;
    private DatabaseService databaseService;
    private TradeService tradeService;
    private RestockService restockService;
    private StockService stockService;
    private SettingsService settingsService;
    private DynamicTradeStorageService dynamicTradeStorageService;
    private TradeCompletionService tradeCompletionService;
    private PerformanceMonitorService performanceMonitorService;
    private VillagerLevelService villagerLevelService;
    private ReputationService reputationService;
    private TradeHookManager tradeHookManager;
    private TradeEnhancementService tradeEnhancementService;
    private CustomEventListener customEventListener;
    private MetricsService metricsService;
    private HealthCheckService healthCheckService;
    private MetricsEndpoint metricsEndpoint;
    private Connection databaseConnection;
    private File pricesFile;

    @Override
    public void onEnable() {
        // Initialize static registries
        com.alan.VillagerTradeManager.services.TradeRegistry.initialize();
        com.alan.VillagerTradeManager.services.SimpleTradeMapper.initialize();

        initializePlatform();
        initializeConfiguration();
        initializeDatabaseSystems();
        initializeCoreServices();
        initializeDynamicTradeServices();
        initializeBusinessServices();
        initializeMetricsAndMonitoring();
        loadPluginData();
        registerEventHandlers();
        registerCommands();
        startMonitoringTasks();
        logStartupComplete();
    }

    private void initializePlatform() {
        platformService = new PlatformService(this);
        taskScheduler = platformService.getScheduler();
    }

    private void initializeConfiguration() {
        pricesFile = new File(getDataFolder(), "prices.dat");
        getDataFolder().mkdirs();
        saveDefaultConfig();
        reloadConfig();
    }

    private void initializeDatabaseSystems() {
        try {
            databaseManager = new DatabaseManager(this);
            databaseManager.initialize(getConfig().getConfigurationSection("database"));
            databaseService = new DatabaseService(this, databaseManager.getProvider());
            settingsService = new SettingsService(this, databaseService);
            if (getConfig().getBoolean("logging.startup_verbose", false)) {
                getLogger().info("Database system initialized successfully");
            }
        } catch (Exception e) {
            getLogger().severe("Failed to initialize database system: " + e.getMessage());
        }

        initializeDatabase();
        initializeSchema();
    }

    private void initializeCoreServices() {
        performanceMonitorService = new PerformanceMonitorService(this, taskScheduler);
        if (getConfig().getBoolean("logging.startup_verbose", false)) {
            getLogger().info("Performance monitoring service initialized successfully");
        }
    }

    private void initializeDynamicTradeServices() {
        try {
            dynamicTradeStorageService = new DynamicTradeStorageService(this, databaseManager.getProvider(),
                    databaseService);
            tradeCompletionService = new TradeCompletionService(this,
                    new com.alan.VillagerTradeManager.services.TradeRegistry(),
                    new com.alan.VillagerTradeManager.services.SimpleTradeMapper(),
                    dynamicTradeStorageService);

            tradeCompletionService.refreshCache();
            if (getConfig().getBoolean("logging.startup_verbose", false)) {
                getLogger().info("Dynamic Trade Detection services initialized successfully");
            }
        } catch (Exception e) {
            getLogger().severe("Failed to initialize Dynamic Trade Detection services: " + e.getMessage());
            getLogger().severe("Plugin will continue with basic functionality only");
        }
    }

    private void initializeBusinessServices() {
        stockService = new StockService(this, databaseService, settingsService);
        reputationService = new ReputationService(this, databaseService);
        tradeHookManager = new TradeHookManager(this);
        tradeService = new TradeService(this, settingsService, dynamicTradeStorageService, performanceMonitorService,
                stockService, reputationService);
        restockService = new RestockService(this, databaseService, settingsService);
        villagerLevelService = new VillagerLevelService(this, databaseService);
        tradeEnhancementService = new TradeEnhancementService(this, databaseService, settingsService, reputationService, tradeService);
        customEventListener = new CustomEventListener(this);
    }

    private void initializeMetricsAndMonitoring() {
        try {
            metricsService = new MetricsService(this);
            healthCheckService = new HealthCheckService(this, metricsService);
            metricsEndpoint = new MetricsEndpoint(this, metricsService, healthCheckService);

            metricsEndpoint.initialize();

            if (getConfig().getBoolean("logging.startup_verbose", false)) {
                getLogger().info("V11 Enterprise metrics and monitoring initialized successfully");
            }
        } catch (Exception e) {
            getLogger().severe("Failed to initialize V11 enterprise features: " + e.getMessage());
            getLogger().severe("Plugin will continue without metrics and monitoring");
        }
    }

    private void loadPluginData() {
        loadCustomPricesFromFile();

    }

    private void registerEventHandlers() {
        getServer().getPluginManager().registerEvents(
                new VillagerTradeListener(this, tradeService, restockService, platformService, reputationService),
                this);

        // Register custom event listener for API events
        if (customEventListener != null) {
            getServer().getPluginManager().registerEvents(customEventListener, this);
        }

    }

    private void registerCommands() {
        getCommand("vtrade").setExecutor(new VillagerTradeCommand(this, settingsService, tradeService, restockService));
        getCommand("vtrade")
                .setTabCompleter(new VillagerTradeCommand(this, settingsService, tradeService, restockService));
    }

    private void startMonitoringTasks() {
        startTradeMonitor();
        startRestockMonitor();
        startStockRestockMonitor();
        startDynamicTradeCacheCleanup();
        startDynamicTradeCacheCleanup();
    }

    /**
     * Start periodic cleanup of DynamicTradeDetector caches.
     * Runs every 30 minutes (36,000 ticks) to prevent memory accumulation.
     */
    private void startDynamicTradeCacheCleanup() {
        if (tradeService != null && tradeService.getDynamicTradeDetector() != null) {
            taskScheduler.runAsyncRepeating(() -> {
                try {
                    tradeService.getDynamicTradeDetector().cleanupExpiredCache();
                    if (getConfig().getBoolean("logging.cache_cleanup", false)) {
                        getLogger().info("Dynamic trade cache cleanup completed");
                    }
                } catch (Exception e) {
                    getLogger().warning("Error during dynamic trade cache cleanup: " + e.getMessage());
                }
            }, 36000L, 36000L); // 30 minutes initial delay, 30 minutes interval
        }
    }

    private void logStartupComplete() {
        if (getConfig().getBoolean("logging.startup_verbose", false)) {
            getLogger().info("Minecraft Villager Trade Manager plugin enabled!");
            getLogger().info("Complete control over villager trading economics.");
            getLogger().info("Compatible with Minecraft versions 1.20.x - 1.21.x");
            getLogger().info("Platform: " + platformService.getDetectedPlatform() + " | Scheduler: "
                    + taskScheduler.getSchedulerName());
        }
    }

    @Override
    public void onDisable() {

        getLogger().info("Minecraft Villager Trade Manager plugin disabling...");

        if (taskScheduler != null) {
            taskScheduler.cancelAllTasks();
        }

        if (tradeService != null) {
            tradeService.shutdown();
        }

        if (restockService != null) {
            restockService.shutdown();
        }

        if (stockService != null) {
            stockService.shutdown();
        }

        if (villagerLevelService != null) {
            villagerLevelService.cleanupCache();
        }

        com.alan.VillagerTradeManager.services.TradeRegistry.clearAllStaticReferences();
        com.alan.VillagerTradeManager.services.SimpleTradeMapper.clearAllStaticReferences();

        if (metricsEndpoint != null) {
            metricsEndpoint.shutdown();
        }

        if (tradeEnhancementService != null) {
            tradeEnhancementService.shutdown();
        }

        if (tradeService != null) {
            saveCustomPricesToFile();
        }

        closeDatabase();

        getLogger().info("Minecraft Villager Trade Manager plugin disabled successfully!");
    }

    private void initializeDatabase() {
        try {

            File dbFile = new File(getDataFolder(), "villager_data.db");
            if (!dbFile.exists()) {
                getDataFolder().mkdirs();
            }

            String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
            databaseConnection = DriverManager.getConnection(url);

            if (getConfig().getBoolean("logging.startup_verbose", false)) {
                getLogger().info("Database connection established successfully");
            }

        } catch (SQLException e) {
            getLogger().severe("Could not initialize database: " + e.getMessage());
        }
    }

    private void closeDatabase() {
        try {
            if (databaseConnection != null && !databaseConnection.isClosed()) {
                databaseConnection.close();
                getLogger().info("Database connection closed successfully");
            }
        } catch (SQLException e) {
            getLogger().severe("Could not close database connection: " + e.getMessage());
        }
    }

    private void initializeSchema() {
        try {
            databaseConnection.setAutoCommit(true);
            try (var stmt = databaseConnection.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS settings (key TEXT PRIMARY KEY, value TEXT)");
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS custom_prices (item_key TEXT PRIMARY KEY, price INTEGER NOT NULL)");
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS villager_restock_data (villager_uuid TEXT PRIMARY KEY, last_restock_time INTEGER, restock_count_today INTEGER, last_reset_day INTEGER)");
                stmt.execute("CREATE TABLE IF NOT EXISTS villager_progression (" +
                        "villager_uuid TEXT PRIMARY KEY, " +
                        "current_xp INTEGER NOT NULL DEFAULT 0, " +
                        "current_level INTEGER NOT NULL DEFAULT 1, " +
                        "total_xp_earned INTEGER NOT NULL DEFAULT 0, " +
                        "profession TEXT, " +
                        "last_updated INTEGER NOT NULL DEFAULT 0, " +
                        "created_at INTEGER NOT NULL DEFAULT 0)");
                stmt.execute(
                        "CREATE INDEX IF NOT EXISTS idx_villager_progression_level ON villager_progression(current_level)");
                stmt.execute(
                        "CREATE INDEX IF NOT EXISTS idx_villager_progression_profession ON villager_progression(profession)");
            }
            if (getConfig().getBoolean("logging.startup_verbose", false)) {
                getLogger().info("Database schema initialized successfully");
            }
        } catch (SQLException e) {
            getLogger().severe("Failed to initialize database schema: " + e.getMessage());
        }
    }

    private void startTradeMonitor() {
        if (tradeService != null) {
            tradeService.startTradeMonitor(platformService, taskScheduler);
        }
    }

    private void startRestockMonitor() {
        if (restockService != null) {
            restockService.startRestockMonitor(platformService, taskScheduler);
        }
    }

    private void startStockRestockMonitor() {
        if (stockService != null) {
            stockService.startRestockScheduler(platformService, taskScheduler);
        }
    }

    private void saveCustomPricesToFile() {
        if (tradeService != null) {
            try {
                tradeService.saveCustomPricesToFile(pricesFile);
            } catch (DatabaseException e) {
                getLogger().severe("Failed to save custom prices to file: " + e.getMessage());
                if (e.getTableName() != null) {
                    getLogger().severe("Table: " + e.getTableName() + " | Operation: " + e.getOperation());
                }
            }
        }
    }

    private void loadCustomPricesFromFile() {
        if (tradeService != null) {
            try {
                tradeService.loadCustomPricesFromFile(pricesFile);
            } catch (DatabaseException e) {
                getLogger().severe("Failed to load custom prices from file: " + e.getMessage());
                if (e.getTableName() != null) {
                    getLogger().severe("Table: " + e.getTableName() + " | Operation: " + e.getOperation());
                }
            }
        }
    }

    public PlatformService getPlatformService() {
        return platformService;
    }

    public TaskScheduler getTaskScheduler() {
        return taskScheduler;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public DatabaseService getDatabaseService() {
        return databaseService;
    }

    public TradeService getTradeService() {
        return tradeService;
    }

    public RestockService getRestockService() {
        return restockService;
    }

    public StockService getStockService() {
        return stockService;
    }

    public SettingsService getSettingsService() {
        return settingsService;
    }

    public DynamicTradeStorageService getDynamicTradeStorageService() {
        return dynamicTradeStorageService;
    }

    public TradeCompletionService getTradeCompletionService() {
        return tradeCompletionService;
    }

    public PerformanceMonitorService getPerformanceMonitorService() {
        return performanceMonitorService;
    }

    public VillagerLevelService getVillagerLevelService() {
        return villagerLevelService;
    }

    public ReputationService getReputationService() {
        return reputationService;
    }

    public TradeHookManager getTradeHookManager() {
        return tradeHookManager;
    }

    public CustomEventListener getCustomEventListener() {
        return customEventListener;
    }

    public MetricsService getMetricsService() {
        return metricsService;
    }

    public HealthCheckService getHealthCheckService() {
        return healthCheckService;
    }

    public MetricsEndpoint getMetricsEndpoint() {
        return metricsEndpoint;
    }

    public TradeEnhancementService getTradeEnhancementService() {
        return tradeEnhancementService;
    }

    public Connection getDatabaseConnection() {
        return databaseConnection;
    }

    public File getPricesFile() {
        return pricesFile;
    }
}
