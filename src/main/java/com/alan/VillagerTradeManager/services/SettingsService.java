package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;

import java.sql.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class SettingsService {

    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;

    private boolean tradeManagementEnabled = true;
    private boolean customRestockEnabled = false;
    private boolean unlimitedRestock = false;
    private boolean instantRestockEnabled = false;
    private int restockIntervalMinutes = 30;
    private int restockLimitPerDay = 3;

    // Price dynamics settings
    private boolean priceDynamicsEnabled = true;
    private boolean reputationPricingEnabled = true;
    private boolean heroDiscountEnabled = true;
    private boolean demandPricingEnabled = true;

    // Profession toggles
    private final Map<String, Boolean> professionToggles = new HashMap<>();

    public SettingsService(VillagerTradeManager plugin, DatabaseService databaseService) {
        this.plugin = plugin;
        this.databaseService = databaseService;

        initializeDatabase();
        loadSettingsFromDatabase();
        initializeProfessionToggles();
    }

    public void initializeDatabase() {
        try {
            createTables();
            plugin.getLogger().info("Database tables initialized successfully");
        } catch (DatabaseException e) {
            logDatabaseException("Could not create database tables", e, Level.SEVERE);
        }
    }

    private void createTables() throws DatabaseException {
        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS custom_prices (" +
                "item_key TEXT PRIMARY KEY, " +
                "price INTEGER NOT NULL" +
                ")", null, "createTables");

        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS settings (" +
                "key TEXT PRIMARY KEY, " +
                "value TEXT" +
                ")", null, "createTables");

        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS villager_restock_data (" +
                "villager_uuid TEXT PRIMARY KEY, " +
                "last_restock_time INTEGER, " +
                "restock_count_today INTEGER, " +
                "last_reset_day INTEGER" +
                ")", null, "createTables");

        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS villager_progression (" +
                "villager_uuid TEXT PRIMARY KEY, " +
                "current_xp INTEGER NOT NULL DEFAULT 0, " +
                "current_level INTEGER NOT NULL DEFAULT 1, " +
                "total_xp_earned INTEGER NOT NULL DEFAULT 0, " +
                "profession TEXT, " +
                "last_updated INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL" +
                ")", null, "createTables");

        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS banned_items (" +
                "item_type TEXT PRIMARY KEY, " +
                "banned_by TEXT, " +
                "banned_at INTEGER, " +
                "reason TEXT" +
                ")", null, "createTables");

        databaseService.executeUpdate("CREATE TABLE IF NOT EXISTS player_reputation (" +
                "player_uuid TEXT PRIMARY KEY, " +
                "reputation_score INTEGER NOT NULL DEFAULT 0, " +
                "raid_participation_count INTEGER NOT NULL DEFAULT 0, " +
                "hero_villager_kills INTEGER NOT NULL DEFAULT 0, " +
                "last_updated INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL" +
                ")", null, "createTables");
    }

    public void loadSettingsFromDatabase() {
        try {
            databaseService.executeQuery("SELECT key, value FROM settings", rs -> {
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
                        case "price_dynamics_enabled":
                            priceDynamicsEnabled = Boolean.parseBoolean(value);
                            break;
                        case "reputation_pricing_enabled":
                            reputationPricingEnabled = Boolean.parseBoolean(value);
                            break;
                        case "hero_discount_enabled":
                            heroDiscountEnabled = Boolean.parseBoolean(value);
                            break;
                        case "demand_pricing_enabled":
                            demandPricingEnabled = Boolean.parseBoolean(value);
                            break;
                        default:
                            // Handle profession toggles
                            if (key.startsWith("profession_") && key.endsWith("_enabled")) {
                                String profession = key.substring(11, key.length() - 8); // Remove "profession_" prefix and "_enabled" suffix
                                professionToggles.put(profession, Boolean.parseBoolean(value));
                            }
                            break;
                    }
                }
                return null;
            }, "loadSettingsFromDatabase");
        } catch (DatabaseException e) {
            logDatabaseException("Could not load settings from database", e, Level.SEVERE);
        }
    }

    
    public boolean getBooleanSetting(String key) {
        try {
            Boolean result = databaseService.executeQuery("SELECT value FROM settings WHERE key = '" + key + "'", rs -> {
                if (rs.next()) {
                    return Boolean.parseBoolean(rs.getString("value"));
                }
                return null;
            }, "getBooleanSetting");
            if (result != null) {
                return result;
            }
        } catch (DatabaseException e) {
            logDatabaseException("Could not retrieve boolean setting '" + key + "' from database", e, Level.WARNING);
        }

        boolean defaultValue = getDefaultBooleanValue(key);
        return plugin.getConfig().getBoolean("settings." + key.replace("_", "_"), defaultValue);
    }

    
    public int getIntSetting(String key) {
        try {
            Integer result = databaseService.executeQuery("SELECT value FROM settings WHERE key = '" + key + "'", rs -> {
                if (rs.next()) {
                    return Integer.parseInt(rs.getString("value"));
                }
                return null;
            }, "getIntSetting");
            if (result != null) {
                return result;
            }
        } catch (DatabaseException | NumberFormatException e) {
            if (e instanceof DatabaseException) {
                logDatabaseException("Could not retrieve integer setting '" + key + "' from database", e, Level.WARNING);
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
                    case "price_dynamics_enabled":
                        priceDynamicsEnabled = Boolean.parseBoolean(value);
                        break;
                    case "reputation_pricing_enabled":
                        reputationPricingEnabled = Boolean.parseBoolean(value);
                        break;
                    case "hero_discount_enabled":
                        heroDiscountEnabled = Boolean.parseBoolean(value);
                        break;
                    case "demand_pricing_enabled":
                        demandPricingEnabled = Boolean.parseBoolean(value);
                        break;
                    default:
                        // Handle profession toggles
                        if (key.startsWith("profession_") && key.endsWith("_enabled")) {
                            String profession = key.substring(11, key.length() - 8); // Remove "profession_" prefix and "_enabled" suffix
                            professionToggles.put(profession, Boolean.parseBoolean(value));
                        }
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
        databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)", pstmt -> {
                    pstmt.setString(1, key);
                    pstmt.setString(2, value);
                }, "saveSettingToDatabase");
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Saved setting " + key + " = " + value);
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not save setting to database", e, Level.SEVERE);
                return null;
            }
        }, "saveSettingToDatabase");
    }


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

    // Price dynamics settings
    public boolean isPriceDynamicsEnabled() { return priceDynamicsEnabled; }
    public void setPriceDynamicsEnabled(boolean enabled) { priceDynamicsEnabled = enabled; }
    public boolean isReputationPricingEnabled() { return reputationPricingEnabled; }
    public void setReputationPricingEnabled(boolean enabled) { reputationPricingEnabled = enabled; }
    public boolean isHeroDiscountEnabled() { return heroDiscountEnabled; }
    public void setHeroDiscountEnabled(boolean enabled) { heroDiscountEnabled = enabled; }
    public boolean isDemandPricingEnabled() { return demandPricingEnabled; }
    public void setDemandPricingEnabled(boolean enabled) { demandPricingEnabled = enabled; }

    // Profession toggle methods
    private void initializeProfessionToggles() {
        // Initialize all professions to enabled by default
        String[] professions = {
            "armorer", "butcher", "cartographer", "cleric", "farmer",
            "fisherman", "fletcher", "leatherworker", "librarian",
            "mason", "shepherd", "toolsmith", "weaponsmith"
        };

        for (String profession : professions) {
            professionToggles.put(profession, plugin.getConfig().getBoolean("professions." + profession + ".enabled", true));
        }
    }

    /**
     * Checks if trades for a specific profession are enabled
     */
    public boolean isProfessionEnabled(String profession) {
        return professionToggles.getOrDefault(profession.toLowerCase(), true);
    }

    /**
     * Sets the enabled state for a specific profession
     */
    public void setProfessionEnabled(String profession, boolean enabled) {
        professionToggles.put(profession.toLowerCase(), enabled);
        saveSettingToDatabase("profession_" + profession.toLowerCase() + "_enabled", String.valueOf(enabled));
    }

    /**
     * Gets all enabled professions
     */
    public java.util.Set<String> getEnabledProfessions() {
        return professionToggles.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * Gets all disabled professions
     */
    public java.util.Set<String> getDisabledProfessions() {
        return professionToggles.entrySet().stream()
                .filter(entry -> !entry.getValue())
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
    }
    
    public void banItem(String itemType, String bannedBy) {
        databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("INSERT OR REPLACE INTO banned_items (item_type, banned_by, banned_at, reason) VALUES (?, ?, ?, ?)", pstmt -> {
                    pstmt.setString(1, itemType.toUpperCase());
                    pstmt.setString(2, bannedBy);
                    pstmt.setLong(3, System.currentTimeMillis());
                    pstmt.setString(4, "Item disabled from villager trades");
                }, "banItem");
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Banned item: " + itemType + " (banned by: " + bannedBy + ")");
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not ban item in database", e, Level.SEVERE);
                return null;
            }
        }, "banItem");
    }

    
    public void unbanItem(String itemType) {
        databaseService.executeAsync(() -> {
            try {
                int rowsAffected = databaseService.executeUpdate("DELETE FROM banned_items WHERE item_type = ?", pstmt -> {
                    pstmt.setString(1, itemType.toUpperCase());
                }, "unbanItem");
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Unbanned item: " + itemType + " (rows affected: " + rowsAffected + ")");
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not unban item in database", e, Level.SEVERE);
                return null;
            }
        }, "unbanItem");
    }

    
    public boolean isItemBanned(String itemType) {
        try {
            return databaseService.executeQuery("SELECT item_type FROM banned_items WHERE item_type = '" + itemType.toUpperCase() + "'", rs -> {
                return rs.next();
            }, "isItemBanned");
        } catch (DatabaseException e) {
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
            databaseService.executeQuery("SELECT item_type FROM banned_items ORDER BY item_type", rs -> {
                while (rs.next()) {
                    String itemType = rs.getString("item_type");
                    bannedItems.add(itemType);
                }
                return null;
            }, "getAllBannedItems");
        } catch (DatabaseException e) {
            logDatabaseException("Failed to retrieve banned items", e, Level.SEVERE);
        }
        return bannedItems;
    }

    
    private void logDatabaseException(String context, Exception e, Level level) {
        DatabaseException dbException = new DatabaseException(context + ": " + e.getMessage(),
                "SettingsService", "database_operation", e);
        plugin.getLogger().log(level, dbException.getMessage());
    }
}

