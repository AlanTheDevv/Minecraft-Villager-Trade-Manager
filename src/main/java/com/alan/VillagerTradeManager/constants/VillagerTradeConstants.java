package com.alan.VillagerTradeManager.constants;


public final class VillagerTradeConstants {

    
    private VillagerTradeConstants() {}

    
    
    public static final long DEFAULT_TRADE_MONITOR_FREQUENCY = 120L;

    
    public static final long TRADE_MONITOR_INITIAL_DELAY = 40L;

    
    public static final int DEFAULT_VILLAGER_SCAN_RADIUS = 32;

    
    public static final long CACHE_TIMEOUT_MS = 60000L;

    
    public static final int MAX_HASH_CACHE_SIZE = 10000;

    
    public static final long TRADE_CACHE_TTL_MS = 300000L;

    
    public static final long COMPLETION_CACHE_TIMEOUT_MS = 300000L;

    
    
    public static final int DEFAULT_DB_THREAD_POOL_SIZE = 2;

    
    public static final int SQLITE_CONNECTION_VALIDATION_TIMEOUT = 5;

    
    public static final int DEFAULT_MIGRATION_BATCH_SIZE = 1000;

    
    public static final int MAX_BACKUP_FILES = 5;

    
    
    public static final int MAX_EMERALD_COST = 64;

    
    public static final int DEFAULT_ENCHANTED_BOOK_COST = 15;

    
    public static final float MAX_DISCOUNT_MULTIPLIER = 0.0f;

    
    
    public static final String DATABASE_FILE_NAME = "villager_data.db";

    
    public static final String PRICES_FILE_NAME = "prices.dat";

    
    public static final String BACKUP_DIRECTORY_NAME = "backups";

    
    public static final String BACKUP_FILE_PREFIX = "villager_data_backup_";

    
    public static final String BACKUP_FILE_SUFFIX = ".db";

    
    
    public static final String CONFIG_TRADE_MANAGEMENT_ENABLED = "trade_management_enabled";

    
    public static final String CONFIG_CUSTOM_RESTOCK_ENABLED = "custom_restock_enabled";

    
    public static final String CONFIG_RESTOCK_INTERVAL_MINUTES = "restock_interval_minutes";

    
    public static final String CONFIG_RESTOCK_LIMIT_PER_DAY = "restock_limit_per_day";

    
    public static final String CONFIG_UNLIMITED_RESTOCK = "unlimited_restock";

    
    public static final String CONFIG_INSTANT_RESTOCK_ENABLED = "instant_restock_enabled";

    
    public static final String CONFIG_DYNAMIC_TRADE_DETECTION_ENABLED = "dynamic_trade_detection_enabled";

    
    
    public static final String CONFIG_LOGGING_DEBUG_TRADES = "logging.debug_trades";

    
    public static final String CONFIG_LOGGING_DEBUG_DATABASE = "logging.debug_database";

    
    
    public static final String PLUGIN_VERSION = "11.0";

    
    public static final String MIN_MINECRAFT_VERSION = "1.20.x";

    
    public static final String MAX_MINECRAFT_VERSION = "1.21.x";

    
    
    public static final String[] MIGRATION_TABLES = {
        "settings",
        "custom_prices",
        "villager_restock_data"
    };

    
    
    public static final long ONE_MINUTE_MS = 60000L;

    
    public static final long ONE_HOUR_MS = 3600000L;

    
    public static final long ONE_DAY_MS = 86400000L;

    
    
    public static final int MAX_COMMAND_LINE_LENGTH = 100;

    
    public static final int TAB_COMPLETION_LIMIT = 50;

    
    
    public static final int MIN_POSITIVE_VALUE = 1;

    
    public static final int CACHE_CLEANUP_THRESHOLD = 1000;

    
    public static final String BACKUP_TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss";

    
    
    public static final long TICKS_TO_MILLIS = 50L;
}

