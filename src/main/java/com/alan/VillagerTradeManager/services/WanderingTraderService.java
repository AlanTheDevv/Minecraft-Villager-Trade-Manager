package com.alan.VillagerTradeManager.services;
import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.model.CustomTradeDefinition;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.Material;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
public class WanderingTraderService {
    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;
    private final TaskScheduler taskScheduler;
    private final Map<String, CustomTradeDefinition> customTrades = new ConcurrentHashMap<>();
    private boolean enabled = true;
    private boolean replaceVanillaTrades = false;
    private int maxCustomTrades = 6;
    public WanderingTraderService(VillagerTradeManager plugin, DatabaseService databaseService, TaskScheduler taskScheduler) {
        this.plugin = plugin;
        this.databaseService = databaseService;
        this.taskScheduler = taskScheduler;
        loadConfiguration();
        loadCustomTrades();
    }
    private void loadConfiguration() {
        this.enabled = plugin.getConfig().getBoolean("wandering_traders.enable_custom_trades", true);
        this.replaceVanillaTrades = plugin.getConfig().getBoolean("wandering_traders.replace_vanilla_trades", false);
        this.maxCustomTrades = plugin.getConfig().getInt("wandering_traders.max_custom_trades", 6);
    }
    private void loadCustomTrades() {
        try {
            databaseService.executeQuery(
                    "SELECT * FROM wandering_trader_trades",
                    rs -> {
                        customTrades.clear();
                        while (rs.next()) {
                            String itemType = rs.getString("item_type");
                            int quantity = rs.getInt("item_quantity");
                            int emeraldCost = rs.getInt("emerald_cost");
                            long createdAt = rs.getLong("created_at");
                            CustomTradeDefinition trade = new CustomTradeDefinition(itemType, quantity, emeraldCost,
                                    createdAt);
                            customTrades.put(trade.getTradeId(), trade);
                        }
                        return null;
                    },
                    "loadCustomTrades");
            if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                plugin.getLogger().info("Loaded " + customTrades.size() + " wandering trader custom trades");
            }
        } catch (DatabaseException e) {
            plugin.getLogger().severe("Failed to load wandering trader custom trades: " + e.getMessage());
        }
    }
    public boolean addTrade(String itemType, int quantity, int emeraldCost) throws DatabaseException {
        Material material = Material.matchMaterial(itemType);
        if (material == null) {
            throw new IllegalArgumentException("Invalid item type: " + itemType);
        }
        if (quantity <= 0 || quantity > 64) {
            throw new IllegalArgumentException("Quantity must be between 1 and 64");
        }
        if (emeraldCost <= 0 || emeraldCost > 64) {
            throw new IllegalArgumentException("Emerald cost must be between 1 and 64");
        }
        CustomTradeDefinition trade = new CustomTradeDefinition(material.name(), quantity, emeraldCost);
        databaseService.executeUpdate(
                "INSERT OR REPLACE INTO wandering_trader_trades (trade_id, item_type, item_quantity, emerald_cost, created_at) VALUES (?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, trade.getTradeId());
                    pstmt.setString(2, trade.getItemType());
                    pstmt.setInt(3, trade.getQuantity());
                    pstmt.setInt(4, trade.getEmeraldCost());
                    pstmt.setLong(5, trade.getCreatedAt());
                },
                "addWanderingTraderTrade");
        customTrades.put(trade.getTradeId(), trade);
        return true;
    }
    public boolean removeTrade(String itemType) throws DatabaseException {
        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, CustomTradeDefinition> entry : customTrades.entrySet()) {
            if (entry.getValue().getItemType().equalsIgnoreCase(itemType)) {
                toRemove.add(entry.getKey());
            }
        }
        if (toRemove.isEmpty()) {
            return false;
        }
        for (String tradeId : toRemove) {
            databaseService.executeUpdate(
                    "DELETE FROM wandering_trader_trades WHERE trade_id = ?",
                    pstmt -> pstmt.setString(1, tradeId),
                    "removeWanderingTraderTrade");
            customTrades.remove(tradeId);
        }
        return true;
    }
    public int clearAllTrades() throws DatabaseException {
        int count = customTrades.size();
        databaseService.executeUpdate(
                "DELETE FROM wandering_trader_trades",
                null,
                "clearWanderingTraderTrades");
        customTrades.clear();
        return count;
    }
    public Collection<CustomTradeDefinition> getAllTrades() {
        return new ArrayList<>(customTrades.values());
    }
    public void applyCustomTrades(WanderingTrader trader) {
        if (!enabled || customTrades.isEmpty()) {
            return;
        }

        // Schedule entity operations on the correct thread for Folia compatibility
        taskScheduler.runSyncForEntity(trader, () -> {
            List<MerchantRecipe> recipes = new ArrayList<>();
            if (!replaceVanillaTrades) {
                recipes.addAll(trader.getRecipes());
            }
            int added = 0;
            for (CustomTradeDefinition trade : customTrades.values()) {
                if (added >= maxCustomTrades) {
                    break;
                }
                try {
                    MerchantRecipe recipe = createRecipe(trade);
                    recipes.add(recipe);
                    added++;
                } catch (Exception e) {
                    plugin.getLogger().warning(
                            "Failed to create wandering trader recipe for " + trade.getItemType() + ": " + e.getMessage());
                }
            }
            trader.setRecipes(recipes);
            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Applied " + added + " custom trades to wandering trader");
            }
        });
    }
    private MerchantRecipe createRecipe(CustomTradeDefinition trade) {
        Material material = Material.valueOf(trade.getItemType());
        ItemStack result = new ItemStack(material, trade.getQuantity());
        MerchantRecipe recipe = new MerchantRecipe(result, 999); 
        recipe.addIngredient(new ItemStack(Material.EMERALD, trade.getEmeraldCost()));
        return recipe;
    }
    public boolean isEnabled() {
        return enabled;
    }
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    public boolean isReplaceVanillaTrades() {
        return replaceVanillaTrades;
    }
    public void setReplaceVanillaTrades(boolean replaceVanillaTrades) {
        this.replaceVanillaTrades = replaceVanillaTrades;
    }
    public int getMaxCustomTrades() {
        return maxCustomTrades;
    }
    public void setMaxCustomTrades(int maxCustomTrades) {
        this.maxCustomTrades = maxCustomTrades;
    }
}
