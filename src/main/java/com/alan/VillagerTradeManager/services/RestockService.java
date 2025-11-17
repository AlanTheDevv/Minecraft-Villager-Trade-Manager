package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;

import java.sql.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;


public class RestockService {

    private final VillagerTradeManager plugin;
    private final Connection databaseConnection;
    private final com.alan.VillagerTradeManager.database.AsyncDatabaseExecutor databaseExecutor;
    private final SettingsService settingsService;

    
    private boolean customRestockEnabled;
    private int restockIntervalMinutes;
    private int restockLimitPerDay;
    private boolean unlimitedRestock;
    private boolean instantRestockEnabled; 

    private Map<UUID, RestockData> villagerRestockData = new ConcurrentHashMap<>();
    private static final int MAX_RESTOCK_CACHE_SIZE = 5000; 

    public RestockService(VillagerTradeManager plugin, Connection databaseConnection,
                          com.alan.VillagerTradeManager.database.AsyncDatabaseExecutor databaseExecutor,
                          SettingsService settingsService) {
        this.plugin = plugin;
        this.databaseConnection = databaseConnection;
        this.databaseExecutor = databaseExecutor;
        this.settingsService = settingsService;

        
        createRestockTable();

        
        loadSettings();
    }

    private void loadSettings() {
        this.customRestockEnabled = settingsService.isCustomRestockEnabled();
        this.restockIntervalMinutes = settingsService.getRestockIntervalMinutes();
        this.restockLimitPerDay = settingsService.getRestockLimitPerDay();
        this.unlimitedRestock = settingsService.isUnlimitedRestock();
        this.instantRestockEnabled = settingsService.isInstantRestockEnabled();
    }

    private void createRestockTable() {
        try {
            String createRestockTableSQL = "CREATE TABLE IF NOT EXISTS villager_restock_data (" +
                    "villager_uuid TEXT PRIMARY KEY, " +
                    "last_restock_time INTEGER, " +
                    "restock_count_today INTEGER, " +
                    "last_reset_day INTEGER" +
                    ");";

            try (Statement stmt = databaseConnection.createStatement()) {
                stmt.execute(createRestockTableSQL);
            }
        } catch (SQLException e) {
            logDatabaseException("Could not create restock table", e, Level.SEVERE);
        }
    }

    public void processVillagerRestock(Villager villager) {
        
        if (instantRestockEnabled) return;

        if (!customRestockEnabled) return;

        UUID villagerUUID = villager.getUniqueId();
        long currentTime = System.currentTimeMillis();
        long currentDay = currentTime / (24 * 60 * 60 * 1000); 

        
        RestockData restockData = loadVillagerRestockData(villagerUUID);

        
        if (restockData.lastResetDay != currentDay) {
            restockData.restockCountToday = 0;
            restockData.lastResetDay = currentDay;
        }

        
        if (!unlimitedRestock && restockData.restockCountToday >= restockLimitPerDay) {
            return; 
        }

        
        if (currentTime - restockData.lastRestockTime < (restockIntervalMinutes * 60 * 1000L)) {
            return; 
        }

        
        restockVillagerTrades(villager);

        
        restockData.lastRestockTime = currentTime;
        restockData.restockCountToday++;
        saveVillagerRestockData(villagerUUID, restockData);
    }

    public void restockVillagerTrades(Villager villager) {
        
        List<MerchantRecipe> recipes = new ArrayList<>();
        for (MerchantRecipe recipe : villager.getRecipes()) {
            MerchantRecipe newRecipe = new MerchantRecipe(
                    recipe.getResult(),
                    0, 
                    recipe.getMaxUses(),
                    recipe.hasExperienceReward(),
                    recipe.getVillagerExperience(),
                    recipe.getPriceMultiplier()
            );
            newRecipe.setIngredients(new ArrayList<>(recipe.getIngredients()));
            newRecipe.setDemand(recipe.getDemand());
            newRecipe.setSpecialPrice(recipe.getSpecialPrice());
            recipes.add(newRecipe);
        }
        villager.setRecipes(recipes);
    }

    
    private RestockData loadVillagerRestockData(UUID villagerUUID) {
        
        RestockData data = villagerRestockData.get(villagerUUID);
        if (data != null) {
            return data;
        }

        
        
        data = new RestockData(0, 0, 0);
        villagerRestockData.put(villagerUUID, data);

        
        
        databaseExecutor.queryAsync(connection -> {
            try {
                String selectSQL = "SELECT last_restock_time, restock_count_today, last_reset_day FROM villager_restock_data WHERE villager_uuid = ?";
                try (PreparedStatement pstmt = connection.prepareStatement(selectSQL)) {
                    pstmt.setString(1, villagerUUID.toString());
                    ResultSet rs = pstmt.executeQuery();
                    if (rs.next()) {
                        return new RestockData(
                                rs.getLong("last_restock_time"),
                                rs.getInt("restock_count_today"),
                                rs.getLong("last_reset_day")
                        );
                    }
                }
            } catch (SQLException e) {
                logDatabaseException("Could not load villager restock data", e, Level.SEVERE);
            }
            return new RestockData(0, 0, 0);
        }, databaseConnection).thenAccept(loadedData -> {
            
            if (loadedData != null) {
                villagerRestockData.put(villagerUUID, loadedData);
                
                enforceCacheSizeLimit();
            }
        }).exceptionally(throwable -> {
            plugin.getLogger().warning("Failed to load restock data for villager " + villagerUUID + ": " + throwable.getMessage());
            return null;
        });

        
        enforceCacheSizeLimit();

        
        return data;
    }

    
    private void enforceCacheSizeLimit() {
        if (villagerRestockData.size() >= MAX_RESTOCK_CACHE_SIZE) {
            
            Iterator<Map.Entry<UUID, RestockData>> iterator = villagerRestockData.entrySet().iterator();
            
            final int CACHE_CLEANUP_BATCH_SIZE = 100;
            int toRemove = Math.max(CACHE_CLEANUP_BATCH_SIZE, villagerRestockData.size() - MAX_RESTOCK_CACHE_SIZE + CACHE_CLEANUP_BATCH_SIZE);
            for (int i = 0; i < toRemove && iterator.hasNext(); i++) {
                iterator.next();
                iterator.remove();
            }
            plugin.getLogger().fine("Cleaned up " + toRemove + " old restock cache entries");
        }
    }

    private void saveVillagerRestockData(UUID villagerUUID, RestockData data) {
        databaseExecutor.executeAsync(() -> {
            try {
                String insertSQL = "INSERT OR REPLACE INTO villager_restock_data (villager_uuid, last_restock_time, restock_count_today, last_reset_day) VALUES (?, ?, ?, ?)";
                try (PreparedStatement pstmt = databaseConnection.prepareStatement(insertSQL)) {
                    pstmt.setString(1, villagerUUID.toString());
                    pstmt.setLong(2, data.lastRestockTime);
                    pstmt.setInt(3, data.restockCountToday);
                    pstmt.setLong(4, data.lastResetDay);
                    pstmt.executeUpdate();
                }
            } catch (SQLException e) {
                logDatabaseException("Could not save villager restock data", e, Level.SEVERE);
            }
        });
    }

    
    public void handleInstantRestock(Villager villager, PlatformService platformService, TaskScheduler taskScheduler) {
        if (!instantRestockEnabled) return;

        
        platformService.executeRegionSafeForEntity(taskScheduler, villager, () -> restockVillagerTrades(villager));
    }

    public void startRestockMonitor(PlatformService platformService, TaskScheduler taskScheduler) {
        
        long tradeFreq = plugin.getConfig().getLong("performance.trade_monitor_frequency", 120L);
        long restockFreq = Math.max(tradeFreq * 20, 2400L); 
        long initialDelay = 80L; 

        taskScheduler.runSyncRepeating(() -> {
            if (!customRestockEnabled) return;

            
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                
                platformService.executeRegionSafe(taskScheduler, player.getLocation(), () -> {
                    processPlayerRestock(player);
                });
            }
        }, initialDelay, restockFreq); 
    }

    
    private void processPlayerRestock(Player player) {
        
        int scanRadius = plugin.getConfig().getInt("performance.villager_scan_radius", 32);

        try {
            player.getNearbyEntities(scanRadius, scanRadius, scanRadius).stream()
                    .filter(entity -> entity instanceof Villager)
                    .map(entity -> (Villager) entity)
                    .forEach(villager -> {
                        processVillagerRestock(villager);
                    });
        } catch (NoSuchMethodError e) {
            
            for (org.bukkit.entity.Entity entity : player.getWorld().getEntities()) {
                if (entity instanceof Villager && entity.getLocation().distance(player.getLocation()) <= scanRadius) {
                    Villager villager = (Villager) entity;
                    processVillagerRestock(villager);
                }
            }
        }
    }

    
    public boolean isCustomRestockEnabled() { return customRestockEnabled; }
    public void setCustomRestockEnabled(boolean enabled) { this.customRestockEnabled = enabled; }
    public int getRestockIntervalMinutes() { return restockIntervalMinutes; }
    public void setRestockIntervalMinutes(int minutes) { this.restockIntervalMinutes = minutes; }
    public int getRestockLimitPerDay() { return restockLimitPerDay; }
    public void setRestockLimitPerDay(int limit) { this.restockLimitPerDay = limit; }
    public boolean isUnlimitedRestock() { return unlimitedRestock; }
    public void setUnlimitedRestock(boolean unlimited) { this.unlimitedRestock = unlimited; }
    public boolean isInstantRestockEnabled() { return instantRestockEnabled; }
    public void setInstantRestockEnabled(boolean enabled) { this.instantRestockEnabled = enabled; }

    
    private void logDatabaseException(String context, SQLException e, Level level) {
        DatabaseException dbException = new DatabaseException(context + ": " + e.getMessage(),
                "RestockService", "database_operation", e);
        plugin.getLogger().log(level, dbException.getMessage());
    }

    
    public void shutdown() {
        villagerRestockData.clear();
        plugin.getLogger().info("RestockService cache cleared during shutdown");
    }

    
    public Map<String, Object> getCacheStatistics() {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("restockCacheSize", villagerRestockData.size());
        stats.put("restockCacheMax", MAX_RESTOCK_CACHE_SIZE);
        return stats;
    }

    
    private static class RestockData {
        long lastRestockTime;
        int restockCountToday;
        long lastResetDay;

        RestockData(long lastRestockTime, int restockCountToday, long lastResetDay) {
            this.lastRestockTime = lastRestockTime;
            this.restockCountToday = restockCountToday;
            this.lastResetDay = lastResetDay;
        }
    }
}

