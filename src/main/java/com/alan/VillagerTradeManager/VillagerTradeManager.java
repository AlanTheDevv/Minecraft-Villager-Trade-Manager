package com.alan.VillagerTradeManager;

import com.alan.VillagerTradeManager.commands.VillagerTradeCommand;
import com.alan.VillagerTradeManager.commands.MigrationCommand;
import com.alan.VillagerTradeManager.database.*;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.listeners.VillagerTradeListener;
import com.alan.VillagerTradeManager.metrics.HealthCheckService;
import com.alan.VillagerTradeManager.metrics.MetricsEndpoint;
import com.alan.VillagerTradeManager.metrics.MetricsService;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import com.alan.VillagerTradeManager.services.TradeService;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.DynamicTradeStorageService;
import com.alan.VillagerTradeManager.services.TradeCompletionService;
import com.alan.VillagerTradeManager.services.PerformanceMonitorService;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class VillagerTradeManager extends JavaPlugin {

    private PlatformService platformService;
    private TaskScheduler taskScheduler;
    private DatabaseManager databaseManager;
    private DatabaseMigrationManager migrationManager;
    private AsyncDatabaseExecutor databaseExecutor;
    private TradeService tradeService;
    private RestockService restockService;
    private SettingsService settingsService;
    private DynamicTradeStorageService dynamicTradeStorageService;
    private TradeCompletionService tradeCompletionService;
    private PerformanceMonitorService performanceMonitorService;
    private MetricsService metricsService;
    private HealthCheckService healthCheckService;
    private MetricsEndpoint metricsEndpoint;
    private Connection databaseConnection;
    private File pricesFile;

    @Override
    public void onEnable() {
        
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
            getLogger().info("V11 Database system initialized successfully");

            
            migrationManager = new DatabaseMigrationManager(this, databaseManager);
            getLogger().info("V11 Migration system initialized successfully");
        } catch (Exception e) {
            getLogger().severe("Failed to initialize V11 database system: " + e.getMessage());
            getLogger().severe("Falling back to legacy database system");
        }

        
        int poolSize = getConfig().getInt("advanced.db_thread_pool_size", 2);
        databaseExecutor = new AsyncDatabaseExecutor(this, poolSize);

        
        initializeDatabase();

        
        settingsService = new SettingsService(this, databaseConnection, databaseExecutor);

        
        DatabaseMigrationUtils migrationUtils = new DatabaseMigrationUtils(this, databaseConnection);
        migrationUtils.performMigrations();

        if (!migrationUtils.validateSchema()) {
            getLogger().severe("Database schema validation failed! Plugin may not work correctly.");
        }
    }

    
    private void initializeCoreServices() {
        performanceMonitorService = new PerformanceMonitorService(this, taskScheduler);
        getLogger().info("Performance monitoring service initialized successfully");
    }

    
    private void initializeDynamicTradeServices() {
        try {
            
            DatabaseProvider dbProvider = new com.alan.VillagerTradeManager.database.SQLiteDatabaseProvider(
                new java.io.File(getDataFolder(), "villager_data.db").getAbsolutePath());

            dynamicTradeStorageService = new DynamicTradeStorageService(this, dbProvider, databaseExecutor);
            tradeCompletionService = new TradeCompletionService(this,
                new com.alan.VillagerTradeManager.services.TradeRegistry(),
                new com.alan.VillagerTradeManager.services.SimpleTradeMapper(),
                dynamicTradeStorageService);

            
            tradeCompletionService.refreshCache();

            getLogger().info("Dynamic Trade Detection services initialized successfully");
        } catch (Exception e) {
            getLogger().severe("Failed to initialize Dynamic Trade Detection services: " + e.getMessage());
            getLogger().severe("Plugin will continue with basic functionality only");
        }
    }

    
    private void initializeBusinessServices() {
        tradeService = new TradeService(this, settingsService, dynamicTradeStorageService, performanceMonitorService);
        restockService = new RestockService(this, databaseConnection, databaseExecutor, settingsService);
    }

    
    private void initializeMetricsAndMonitoring() {
        try {
            metricsService = new MetricsService(this);
            healthCheckService = new HealthCheckService(this, metricsService);
            metricsEndpoint = new MetricsEndpoint(this, metricsService, healthCheckService);

            
            metricsEndpoint.initialize();

            getLogger().info("V11 Enterprise metrics and monitoring initialized successfully");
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
            new VillagerTradeListener(this, tradeService, restockService, platformService), this);
    }

    
    private void registerCommands() {
        getCommand("villagertrade").setExecutor(new VillagerTradeCommand(this, settingsService, tradeService, restockService));
        getCommand("villagertrade").setTabCompleter(new VillagerTradeCommand(this, settingsService, tradeService, restockService));

        
        if (migrationManager != null) {
            getCommand("vtm").setExecutor(new MigrationCommand(this, migrationManager, taskScheduler));
            getCommand("vtm").setTabCompleter(new MigrationCommand(this, migrationManager, taskScheduler));
        }
    }

    
    private void startMonitoringTasks() {
        startTradeMonitor();
        startRestockMonitor();
    }

    
    private void logStartupComplete() {
        getLogger().info("Minecraft Villager Trade Manager plugin enabled!");
        getLogger().info("Complete control over villager trading economics.");
        getLogger().info("Compatible with Minecraft versions 1.20.x - 1.21.x");
        getLogger().info("Platform: " + platformService.getDetectedPlatform() + " | Scheduler: " + taskScheduler.getSchedulerName());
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

        
        
        
        com.alan.VillagerTradeManager.services.TradeRegistry.clearAllStaticReferences();
        com.alan.VillagerTradeManager.services.SimpleTradeMapper.clearAllStaticReferences();

        if (settingsService != null) {
            
        }

        if (dynamicTradeStorageService != null) {
            
        }

        if (performanceMonitorService != null) {
            
        }

        
        if (databaseExecutor != null) {
            databaseExecutor.shutdown();
        }

        
        if (metricsEndpoint != null) {
            metricsEndpoint.shutdown();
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

            getLogger().info("Database connection established successfully");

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

    @SuppressWarnings("unchecked")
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

    
    public PlatformService getPlatformService() { return platformService; }
    public TaskScheduler getTaskScheduler() { return taskScheduler; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public DatabaseMigrationManager getMigrationManager() { return migrationManager; }
    public AsyncDatabaseExecutor getDatabaseExecutor() { return databaseExecutor; }
    public TradeService getTradeService() { return tradeService; }
    public RestockService getRestockService() { return restockService; }
    public SettingsService getSettingsService() { return settingsService; }

    
    public DynamicTradeStorageService getDynamicTradeStorageService() { return dynamicTradeStorageService; }
    public TradeCompletionService getTradeCompletionService() { return tradeCompletionService; }

    
    public PerformanceMonitorService getPerformanceMonitorService() { return performanceMonitorService; }

    
    public MetricsService getMetricsService() { return metricsService; }
    public HealthCheckService getHealthCheckService() { return healthCheckService; }
    public MetricsEndpoint getMetricsEndpoint() { return metricsEndpoint; }

    public Connection getDatabaseConnection() { return databaseConnection; }
    public File getPricesFile() { return pricesFile; }
}

