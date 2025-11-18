package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.database.DatabaseProvider;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.inventory.ItemStack;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class DynamicTradeStorageService {

    private final VillagerTradeManager plugin;
    private final DatabaseProvider databaseProvider;
    private final DatabaseService databaseService;

    public DynamicTradeStorageService(VillagerTradeManager plugin, DatabaseProvider databaseProvider, DatabaseService databaseService) {
        this.plugin = plugin;
        this.databaseProvider = databaseProvider;
        this.databaseService = databaseService;
    }

    public CompletableFuture<Void> storeDetectedTrade(DynamicTradeDetector.DetectedTrade detectedTrade) {
        return databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("INSERT OR REPLACE INTO dynamic_trades " +
                        "(trade_id, profession, level, input_item, input_amount, output_item, output_amount, " +
                        "simple_name, detected_at, last_seen, custom_price) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?)", pstmt -> {
                    pstmt.setString(1, detectedTrade.getTradeId());
                    pstmt.setString(2, detectedTrade.getProfession());
                    pstmt.setInt(3, detectedTrade.getLevel());
                    pstmt.setString(4, itemToStorageString(detectedTrade.getIngredients().get(0)));
                    pstmt.setInt(5, detectedTrade.getIngredients().get(0).getAmount());
                    pstmt.setString(6, itemToStorageString(detectedTrade.getResult()));
                    pstmt.setInt(7, detectedTrade.getResult().getAmount());
                    pstmt.setString(8, detectedTrade.getSimpleName());

                    Integer customPrice = getCustomPriceForTrade(detectedTrade.getTradeId());
                    if (customPrice != null) {
                        pstmt.setInt(9, customPrice);
                    } else {
                        pstmt.setNull(9, Types.INTEGER);
                    }
                }, "storeDetectedTrade");

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Stored dynamic trade: " + detectedTrade.getTradeId());
                }

                return null;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "storeDetectedTrade");
    }
    
    public CompletableFuture<Void> storeDetectedTradesBatch(List<DynamicTradeDetector.DetectedTrade> detectedTrades) {
        if (detectedTrades.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }

        return databaseService.executeAsync(() -> {
            try {
                databaseService.executeInTransaction(conn -> {
                    String sql = "INSERT OR REPLACE INTO dynamic_trades " +
                            "(trade_id, profession, level, input_item, input_amount, output_item, output_amount, " +
                            "simple_name, detected_at, last_seen, custom_price) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?)";

                    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        int batchSize = 0;
                        final int MAX_BATCH_SIZE = 50;

                        for (DynamicTradeDetector.DetectedTrade detectedTrade : detectedTrades) {
                            pstmt.setString(1, detectedTrade.getTradeId());
                            pstmt.setString(2, detectedTrade.getProfession());
                            pstmt.setInt(3, detectedTrade.getLevel());
                            pstmt.setString(4, itemToStorageString(detectedTrade.getIngredients().get(0)));
                            pstmt.setInt(5, detectedTrade.getIngredients().get(0).getAmount());
                            pstmt.setString(6, itemToStorageString(detectedTrade.getResult()));
                            pstmt.setInt(7, detectedTrade.getResult().getAmount());
                            pstmt.setString(8, detectedTrade.getSimpleName());

                            Integer customPrice = getCustomPriceForTrade(detectedTrade.getTradeId());
                            if (customPrice != null) {
                                pstmt.setInt(9, customPrice);
                            } else {
                                pstmt.setNull(9, Types.INTEGER);
                            }

                            pstmt.addBatch();
                            batchSize++;

                            if (batchSize >= MAX_BATCH_SIZE) {
                                pstmt.executeBatch();
                                batchSize = 0;
                            }
                        }

                        if (batchSize > 0) {
                            pstmt.executeBatch();
                        }

                        if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                            plugin.getLogger().fine("Batch stored " + detectedTrades.size() + " dynamic trades");
                        }
                    }
                }, "storeDetectedTradesBatch");
                return null;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "storeDetectedTradesBatch");
    }

    
    public CompletableFuture<Void> updateTradeLastSeen(String tradeId) {
        return databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("UPDATE dynamic_trades SET last_seen = CURRENT_TIMESTAMP WHERE trade_id = ?", pstmt -> {
                    pstmt.setString(1, tradeId);
                }, "updateTradeLastSeen");
                return null;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "updateTradeLastSeen");
    }

    
    public CompletableFuture<Map<String, DynamicTradeDetector.DetectedTrade>> loadAllDynamicTrades() {
        return databaseService.executeAsync(() -> {
            Map<String, DynamicTradeDetector.DetectedTrade> trades = new HashMap<>();
            try {
                databaseService.executeQuery("SELECT * FROM dynamic_trades ORDER BY profession, level", rs -> {
                    while (rs.next()) {
                        DynamicTradeDetector.DetectedTrade trade = resultSetToDetectedTrade(rs);
                        if (trade != null) {
                            trades.put(trade.getTradeId(), trade);
                        }
                    }
                    return null;
                }, "loadAllDynamicTrades");
                plugin.getLogger().info("Loaded " + trades.size() + " dynamic trades from database");
                return trades;
            } catch (DatabaseException e) {
                // Wrap DatabaseException in RuntimeException so executeAsync can unwrap it
                throw new RuntimeException(e);
            }
        }, "loadAllDynamicTrades");
    }

    
    public CompletableFuture<List<DynamicTradeDetector.DetectedTrade>> loadTradesForProfession(String profession) {
        return databaseService.executeAsync(() -> {
            try {
                return databaseService.executeQuery("SELECT * FROM dynamic_trades WHERE profession = ? ORDER BY level, detected_at", rs -> {
                    List<DynamicTradeDetector.DetectedTrade> trades = new ArrayList<>();
                    while (rs.next()) {
                        DynamicTradeDetector.DetectedTrade trade = resultSetToDetectedTrade(rs);
                        if (trade != null) {
                            trades.add(trade);
                        }
                    }
                    return trades;
                }, "loadTradesForProfession");
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "loadTradesForProfession");
    }

    
    public CompletableFuture<Boolean> tradeExists(String tradeId) {
        return databaseService.executeAsync(() -> {
            try (Connection conn = databaseService.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT COUNT(*) FROM dynamic_trades WHERE trade_id = ?")) {
                pstmt.setString(1, tradeId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    return rs.next() && rs.getInt(1) > 0;
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "tradeExists");
    }

    
    public CompletableFuture<Void> setCustomPrice(String tradeId, int price) {
        return databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("UPDATE dynamic_trades SET custom_price = ? WHERE trade_id = ?", pstmt -> {
                    pstmt.setInt(1, price);
                    pstmt.setString(2, tradeId);
                }, "setCustomPrice");

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Set custom price for dynamic trade: " + tradeId + " = " + price);
                }

                return null;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "setCustomPrice");
    }

    
    public CompletableFuture<Void> removeCustomPrice(String tradeId) {
        return databaseService.executeAsync(() -> {
            try {
                databaseService.executeUpdate("UPDATE dynamic_trades SET custom_price = NULL WHERE trade_id = ?", pstmt -> {
                    pstmt.setString(1, tradeId);
                }, "removeCustomPrice");

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Removed custom price for dynamic trade: " + tradeId);
                }

                return null;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "removeCustomPrice");
    }

    
    public CompletableFuture<Integer> cleanupOldTrades(int daysOld) {
        return databaseService.executeAsync(() -> {
            try {
                int deleted = databaseService.executeUpdate("DELETE FROM dynamic_trades WHERE last_seen < datetime('now', '-' || ? || ' days')", pstmt -> {
                    pstmt.setInt(1, daysOld);
                }, "cleanupOldTrades");

                if (deleted > 0) {
                    plugin.getLogger().info("Cleaned up " + deleted + " old dynamic trades (" + daysOld + " days old)");
                }

                return deleted;
            } catch (DatabaseException e) {
                plugin.getLogger().severe("Failed to cleanup old trades: " + e.getMessage());
                return 0;
            }
        }, "cleanupOldTrades");
    }

    
    public CompletableFuture<Map<String, Integer>> getTradeStatistics() {
        return databaseService.executeAsync(() -> {
            Map<String, Integer> stats = new HashMap<>();
            try {
                databaseService.executeQuery("SELECT profession, COUNT(*) as count FROM dynamic_trades GROUP BY profession", rs -> {
                    while (rs.next()) {
                        stats.put(rs.getString("profession"), rs.getInt("count"));
                    }
                    return null;
                }, "getTradeStatistics");

                databaseService.executeQuery("SELECT COUNT(*) as total FROM dynamic_trades", rs -> {
                    if (rs.next()) {
                        stats.put("total", rs.getInt("total"));
                    }
                    return null;
                }, "getTradeStatistics");

                return stats;
            } catch (DatabaseException e) {
                throw new RuntimeException(e);
            }
        }, "getTradeStatistics");
    }

    
    private DynamicTradeDetector.DetectedTrade resultSetToDetectedTrade(ResultSet rs) throws SQLException {
        try {
            String tradeId = rs.getString("trade_id");
            String profession = rs.getString("profession");
            int level = rs.getInt("level");

            
            ItemStack inputItem = storageStringToItem(rs.getString("input_item"), rs.getInt("input_amount"));
            List<ItemStack> ingredients = Arrays.asList(inputItem);

            
            ItemStack result = storageStringToItem(rs.getString("output_item"), rs.getInt("output_amount"));

            String simpleName = rs.getString("simple_name");

            
            return new DynamicTradeDetector.DetectedTrade(
                tradeId,
                profession,
                level,
                ingredients,
                result,
                0, 
                12, 
                false, 
                null, 
                simpleName
            );

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to convert ResultSet to DetectedTrade: " + e.getMessage());
            return null;
        }
    }

    
    private String itemToStorageString(ItemStack item) {
        if (item == null) return "null";

        StringBuilder sb = new StringBuilder();
        sb.append(item.getType().name().toLowerCase());

        
        if (item.hasItemMeta()) {
            
            if (item.getType().name().equals("ENCHANTED_BOOK")) {
                
                
            }
        }

        return sb.toString();
    }

    
    private ItemStack storageStringToItem(String storageString, int amount) {
        if (storageString == null || storageString.equals("null")) {
            return new ItemStack(org.bukkit.Material.AIR, amount);
        }

        try {
            
            org.bukkit.Material material = org.bukkit.Material.valueOf(storageString.toUpperCase());
            return new ItemStack(material, amount);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown material in storage string: " + storageString);
            return new ItemStack(org.bukkit.Material.AIR, amount);
        }
    }

    
    public CompletableFuture<DynamicTradeDetector.DetectedTrade> getDetectedTrade(String profession, ItemStack result, List<ItemStack> ingredients) {
        return databaseService.executeAsync(() -> {
            try (Connection conn = databaseService.getConnection()) {
                StringBuilder sql = new StringBuilder("SELECT * FROM dynamic_trades WHERE profession = ? AND output_item = ? AND output_amount = ?");

                List<Object> params = new ArrayList<>();
                params.add(profession);
                params.add(itemToStorageString(result));
                params.add(result.getAmount());

                if (!ingredients.isEmpty()) {
                    sql.append(" AND input_item = ? AND input_amount = ?");
                    ItemStack firstIngredient = ingredients.get(0);
                    params.add(itemToStorageString(firstIngredient));
                    params.add(firstIngredient.getAmount());
                }

                try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                    for (int i = 0; i < params.size(); i++) {
                        Object param = params.get(i);
                        if (param instanceof String) {
                            pstmt.setString(i + 1, (String) param);
                        } else if (param instanceof Integer) {
                            pstmt.setInt(i + 1, (Integer) param);
                        }
                    }

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            return resultSetToDetectedTrade(rs);
                        } else {
                            return null;
                        }
                    }
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to get detected trade: " + e.getMessage());
                return null;
            }
        }, "getDetectedTrade");
    }

    
    public CompletableFuture<Integer> clearOldTrades(int daysOld) {
        return databaseService.executeAsync(() -> {
            try {
                int deleted = databaseService.executeUpdate("DELETE FROM dynamic_trades WHERE last_seen < datetime('now', '-' || ? || ' days')", pstmt -> {
                    pstmt.setInt(1, daysOld);
                }, "clearOldTrades");

                if (deleted > 0) {
                    plugin.getLogger().info("Cleared " + deleted + " old dynamic trade records (" + daysOld + " days old)");
                }

                return deleted;
            } catch (DatabaseException e) {
                plugin.getLogger().severe("Failed to clear old trades: " + e.getMessage());
                return 0;
            }
        }, "clearOldTrades");
    }

    
    private Integer getCustomPriceForTrade(String tradeId) {
        try {
            Connection conn = databaseProvider.getConnection().get();
            String sql = "SELECT price FROM custom_prices WHERE trade_id = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, tradeId);

                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("price");
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to get custom price for trade " + tradeId + ": " + e.getMessage());
        }
        return null;
    }
}

