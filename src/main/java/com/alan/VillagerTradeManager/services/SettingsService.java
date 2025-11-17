package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.database.AsyncDatabaseExecutor;
import com.alan.VillagerTradeManager.exception.DatabaseException;

import java.sql.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;


public class SettingsService {

    private final VillagerTradeManager plugin;
    private Connection databaseConnection;
    private final AsyncDatabaseExecutor databaseExecutor;

    
    private boolean tradeManagementEnabled = true;  
    private boolean customRestockEnabled = false;    
    private boolean unlimitedRestock = false;         
    private boolean instantRestockEnabled = false;    
    private int restockIntervalMinutes = 30;          
    private int restockLimitPerDay = 3;               

    public SettingsService(VillagerTradeManager plugin, Connection databaseConnection, AsyncDatabaseExecutor databaseExecutor) {
        this.plugin = plugin;
        this.databaseConnection = databaseConnection;
        this.databaseExecutor = databaseExecutor;

        
        initializeDatabase();
        loadSettingsFromDatabase();
    }

    public void initializeDatabase() {
        try {
            
            if (databaseConnection == null || databaseConnection.isClosed()) {
                plugin.getLogger().severe("Database connection is not available. Cannot initialize database tables.");
                return;
            }

            
            createTables();
            plugin.getLogger().info("Database tables initialized successfully");
        } catch (SQLException e) {
            logDatabaseException("Could not create database tables", e, Level.SEVERE);
        }
    }

    private void createTables() throws SQLException {
        String createPricesTableSQL = "CREATE TABLE IF NOT EXISTS custom_prices (" +
                "item_key TEXT PRIMARY KEY, " +
                "price INTEGER NOT NULL" +
                ");";

        String createSettingsTableSQL = "CREATE TABLE IF NOT EXISTS settings (" +
                "key TEXT PRIMARY KEY, " +
                "value TEXT" +
                ");";

        String createRestockTableSQL = "CREATE TABLE IF NOT EXISTS villager_restock_data (" +
                "villager_uuid TEXT PRIMARY KEY, " +
                "last_restock_time INTEGER, " +
                "restock_count_today INTEGER, " +
                "last_reset_day INTEGER" +
                ");";

        String createBannedItemsTableSQL = "CREATE TABLE IF NOT EXISTS banned_items (" +
                "item_type TEXT PRIMARY KEY, " +
                "banned_by TEXT, " +
                "banned_at INTEGER, " +
                "reason TEXT" +
                ");";

        try (Statement stmt = databaseConnection.createStatement()) {
            stmt.execute(createPricesTableSQL);
            stmt.execute(createSettingsTableSQL);
            stmt.execute(createRestockTableSQL);
            stmt.execute(createBannedItemsTableSQL);
        }
    }

    public void loadSettingsFromDatabase() {
        try {
            String selectSQL = "SELECT key, value FROM settings";
            try (Statement stmt = databaseConnection.createStatement();
                 ResultSet rs = stmt.executeQuery(selectSQL)) {
                while (rs.next()) {
                    String key = rs.getString("key");
                    String value = rs.getString("value");

                    
                    switch (key) {
                        case "trade_management_enabled":
                            tradeManagementEnabled = Boolean.parseBoolean(value);
                            break;
                        case "custom_restock_enabled":
                            customRestockEnabled = Boolean.parseBoolean(value);
                            break;
                        case "unlimited_restock":
                            unlimitedRestock = Boolean.parseBoolean(value);
                            break;
                        case "instant_restock_enabled":
                            instantRestockEnabled = Boolean.parseBoolean(value);
                            break;
                        case "restock_interval_minutes":
                            try {
                                restockIntervalMinutes = Integer.parseInt(value);
                            } catch (NumberFormatException e) {
                                restockIntervalMinutes = 30; 
                            }
                            break;
                        case "restock_limit_per_day":
                            try {
                                restockLimitPerDay = Integer.parseInt(value);
                            } catch (NumberFormatException e) {
                                restockLimitPerDay = 3; 
                            }
                            break;
                    }
                }
            }
        } catch (SQLException e) {
            logDatabaseException("Could not load settings from database", e, Level.SEVERE);
        }
    }

    
    public boolean getBooleanSetting(String key) {
        try {
            String selectSQL = "SELECT value FROM settings WHERE key = ?";
            try (PreparedStatement pstmt = databaseConnection.prepareStatement(selectSQL)) {
                pstmt.setString(1, key);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    return Boolean.parseBoolean(rs.getString("value"));
                }
            }
        } catch (SQLException e) {
            logDatabaseException("Could not retrieve boolean setting '" + key + "' from database", e, Level.WARNING);
        }

        
        boolean defaultValue = getDefaultBooleanValue(key);
        return plugin.getConfig().getBoolean("settings." + key.replace("_", "_"), defaultValue);
    }

    
    public int getIntSetting(String key) {
        try {
            String selectSQL = "SELECT value FROM settings WHERE key = ?";
            try (PreparedStatement pstmt = databaseConnection.prepareStatement(selectSQL)) {
                pstmt.setString(1, key);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    return Integer.parseInt(rs.getString("value"));
                }
            }
        } catch (SQLException | NumberFormatException e) {
            if (e instanceof SQLException) {
                logDatabaseException("Could not retrieve integer setting '" + key + "' from database", (SQLException) e, Level.WARNING);
            } else {
                plugin.getLogger().warning("Invalid integer value for setting '" + key + "': " + e.getMessage());
            }
        }

        
        int defaultValue = getDefaultIntValue(key);
        return plugin.getConfig().getInt("settings." + key.replace("_", "_"), defaultValue);
    }

    
    public void populateFromMap(Map<String, String> settingsMap) {
        settingsMap.forEach((key, value) -> {
            try {
                switch (key) {
                    case "trade_management_enabled":
                        tradeManagementEnabled = Boolean.parseBoolean(value);
                        break;
                    case "custom_restock_enabled":
                        customRestockEnabled = Boolean.parseBoolean(value);
                        break;
                    case "unlimited_restock":
                        unlimitedRestock = Boolean.parseBoolean(value);
                        break;
                    case "instant_restock_enabled":
                        instantRestockEnabled = Boolean.parseBoolean(value);
                        break;
                    case "restock_interval_minutes":
                        restockIntervalMinutes = Integer.parseInt(value);
                        break;
                    case "restock_limit_per_day":
                        restockLimitPerDay = Integer.parseInt(value);
                        break;
                }
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Invalid value for setting '" + key + "': " + value);
            }
        });
    }

    
    private boolean getDefaultBooleanValue(String key) {
        switch (key) {
            case "trade_management_enabled":
                return true;
            case "custom_restock_enabled":
            case "unlimited_restock":
            case "instant_restock_enabled":
                return false;
            default:
                return false;
        }
    }

    
    private int getDefaultIntValue(String key) {
        switch (key) {
            case "restock_interval_minutes":
                return 30;
            case "restock_limit_per_day":
                return 3;
            default:
                return 0;
        }
    }

    public void saveSettingToDatabase(String key, String value) {
        databaseExecutor.executeAsync(() -> {
            try {
                String insertSQL = "INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)";
                try (PreparedStatement pstmt = databaseConnection.prepareStatement(insertSQL)) {
                    pstmt.setString(1, key);
                    pstmt.setString(2, value);
                    pstmt.executeUpdate();
                }
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Saved setting " + key + " = " + value);
                }
            } catch (SQLException e) {
                logDatabaseException("Could not save setting to database", e, Level.SEVERE);
            }
        });
    }

    public void closeDatabase() {
        try {
            if (databaseConnection != null && !databaseConnection.isClosed()) {
                databaseConnection.close();
            }
        } catch (SQLException e) {
            logDatabaseException("Could not close database connection", e, Level.SEVERE);
        }
    }

    
    public Connection getDatabaseConnection() { return databaseConnection; }

    public boolean isTradeManagementEnabled() { return tradeManagementEnabled; }
    public void setTradeManagementEnabled(boolean enabled) { tradeManagementEnabled = enabled; }
    public boolean isCustomRestockEnabled() { return customRestockEnabled; }
    public void setCustomRestockEnabled(boolean enabled) { customRestockEnabled = enabled; }
    public boolean isUnlimitedRestock() { return unlimitedRestock; }
    public void setUnlimitedRestock(boolean unlimited) { unlimitedRestock = unlimited; }
    public boolean isInstantRestockEnabled() { return instantRestockEnabled; }
    public void setInstantRestockEnabled(boolean enabled) { instantRestockEnabled = enabled; }
    public int getRestockIntervalMinutes() { return restockIntervalMinutes; }
    public void setRestockIntervalMinutes(int minutes) { restockIntervalMinutes = minutes; }
    public int getRestockLimitPerDay() { return restockLimitPerDay; }
    public void setRestockLimitPerDay(int limit) { restockLimitPerDay = limit; }
    
    public void banItem(String itemType, String bannedBy) {
        databaseExecutor.executeAsync(() -> {
            try {
                String insertSQL = "INSERT OR REPLACE INTO banned_items (item_type, banned_by, banned_at, reason) VALUES (?, ?, ?, ?)";
                try (PreparedStatement pstmt = databaseConnection.prepareStatement(insertSQL)) {
                    pstmt.setString(1, itemType.toUpperCase());
                    pstmt.setString(2, bannedBy);
                    pstmt.setLong(3, System.currentTimeMillis());
                    pstmt.setString(4, "Item disabled from villager trades");
                    pstmt.executeUpdate();
                }
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Banned item: " + itemType + " (banned by: " + bannedBy + ")");
                }
            } catch (SQLException e) {
                logDatabaseException("Could not ban item in database", e, Level.SEVERE);
            }
        });
    }

    
    public void unbanItem(String itemType) {
        databaseExecutor.executeAsync(() -> {
            try {
                String deleteSQL = "DELETE FROM banned_items WHERE item_type = ?";
                try (PreparedStatement pstmt = databaseConnection.prepareStatement(deleteSQL)) {
                    pstmt.setString(1, itemType.toUpperCase());
                    int rowsAffected = pstmt.executeUpdate();
                    if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                        plugin.getLogger().fine("Unbanned item: " + itemType + " (rows affected: " + rowsAffected + ")");
                    }
                }
            } catch (SQLException e) {
                logDatabaseException("Could not unban item in database", e, Level.SEVERE);
            }
        });
    }

    
    public boolean isItemBanned(String itemType) {
        try {
            String selectSQL = "SELECT item_type FROM banned_items WHERE item_type = ?";
            try (PreparedStatement pstmt = databaseConnection.prepareStatement(selectSQL)) {
                pstmt.setString(1, itemType.toUpperCase());
                ResultSet rs = pstmt.executeQuery();
                return rs.next();
            }
        } catch (SQLException e) {
            logDatabaseException("Could not check if item is banned", e, Level.WARNING);
            return false;
        }
    }

    
    public boolean isItemBanned(org.bukkit.Material material) {
        return isItemBanned(material.name());
    }

    
    public java.util.List<String> getAllBannedItems() {
        java.util.List<String> bannedItems = new java.util.ArrayList<>();
        try {
            String selectSQL = "SELECT item_type FROM banned_items ORDER BY item_type";
            try (Statement stmt = databaseConnection.createStatement();
                  ResultSet rs = stmt.executeQuery(selectSQL)) {
                while (rs.next()) {
                    String itemType = rs.getString("item_type");
                    bannedItems.add(itemType);
                }
            }
        } catch (SQLException e) {
            logDatabaseException("Failed to retrieve banned items", e, Level.SEVERE);
        }
        return bannedItems;
    }

    
    private void logDatabaseException(String context, SQLException e, Level level) {
        DatabaseException dbException = new DatabaseException(context + ": " + e.getMessage(),
                "SettingsService", "database_operation", e);
        plugin.getLogger().log(level, dbException.getMessage());
    }
}

