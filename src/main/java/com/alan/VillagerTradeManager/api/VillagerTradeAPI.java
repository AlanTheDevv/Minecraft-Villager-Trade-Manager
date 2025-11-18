package com.alan.VillagerTradeManager.api;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Public API for programmatic access to Villager Trade Manager services.
 * This class provides a clean interface for other plugins to interact with
 * villager trading functionality.
 *
 * <p>Usage example:
 * <pre>
 * VillagerTradeAPI api = VillagerTradeAPI.getInstance();
 * if (api != null) {
 *     Map<String, Integer> prices = api.getCustomPrices();
 *     api.setCustomPrice("farmer_wheat_20_emerald_1", 2);
 * }
 * </pre>
 */
public class VillagerTradeAPI {

    private static VillagerTradeAPI instance;
    private final VillagerTradeManager plugin;

    private VillagerTradeAPI(VillagerTradeManager plugin) {
        this.plugin = plugin;
    }

    /**
     * Get the API instance. Returns null if the plugin is not loaded.
     */
    @Nullable
    public static VillagerTradeAPI getInstance() {
        if (instance == null) {
            // Try to get the plugin instance
            try {
                VillagerTradeManager plugin = (VillagerTradeManager)
                    org.bukkit.Bukkit.getPluginManager().getPlugin("Minecraft-Villager-Trade-Manager");
                if (plugin != null) {
                    instance = new VillagerTradeAPI(plugin);
                }
            } catch (Exception e) {
                // Plugin not loaded
                return null;
            }
        }
        return instance;
    }

    // ===== TRADE MANAGEMENT API =====

    /**
     * Get custom prices for all trades.
     */
    @NotNull
    public Map<String, Integer> getCustomPrices() {
        return plugin.getTradeService().getCustomPrices();
    }

    /**
     * Set a custom price for a specific trade.
     * @param tradeKey The trade identifier (profession_tradeId format)
     * @param price The new price in emeralds
     */
    public void setCustomPrice(@NotNull String tradeKey, int price) {
        plugin.getTradeService().getCustomPrices().put(tradeKey, price);
    }

    /**
     * Remove a custom price for a specific trade.
     */
    public void removeCustomPrice(@NotNull String tradeKey) {
        plugin.getTradeService().getCustomPrices().remove(tradeKey);
    }

    /**
     * Check if trade management is enabled.
     */
    public boolean isTradeManagementEnabled() {
        return plugin.getTradeService().isTradeManagementEnabled();
    }

    // ===== VILLAGER LEVEL API =====

    /**
     * Get a villager's current level.
     */
    public int getVillagerLevel(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getCurrentLevel();
        } catch (Exception e) {
            return 1; // Default level
        }
    }

    /**
     * Get a villager's current XP.
     */
    public int getVillagerXP(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getCurrentXp();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Get a villager's total earned XP.
     */
    public int getVillagerTotalXP(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getTotalXpEarned();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Manually set a villager's level.
     */
    public void setVillagerLevel(@NotNull Villager villager, int level) {
        try {
            plugin.getVillagerLevelService().setVillagerLevel(villager, level);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to set villager level: " + e.getMessage());
        }
    }

    /**
     * Award XP to a villager.
     */
    public void awardVillagerXP(@NotNull Villager villager, int xpAmount) {
        try {
            plugin.getVillagerLevelService().addVillagerXp(villager, xpAmount);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to award villager XP: " + e.getMessage());
        }
    }

    // ===== STOCK MANAGEMENT API =====

    /**
     * Get the current stock level for a specific trade.
     */
    public int getTradeStock(@NotNull Villager villager, @NotNull String profession, @NotNull String tradeId) {
        if (plugin.getStockService() == null) return -1;
        return plugin.getStockService().getCurrentStock(villager, profession, tradeId);
    }

    /**
     * Set the stock level for a specific trade.
     */
    public void setTradeStock(@NotNull Villager villager, @NotNull String profession,
                             @NotNull String tradeId, int stockLevel) {
        if (plugin.getStockService() != null) {
            plugin.getStockService().setMaxStock(villager, profession, tradeId, stockLevel);
        }
    }

    /**
     * Check if a trade is available (not out of stock).
     */
    public boolean isTradeAvailable(@NotNull Villager villager, @NotNull String profession, @NotNull String tradeId) {
        if (plugin.getStockService() == null) return true;
        return plugin.getStockService().isTradeAvailable(villager, profession, tradeId);
    }

    // ===== REPUTATION API =====

    /**
     * Get a player's reputation tier.
     */
    @NotNull
    public String getPlayerReputationTier(@NotNull Player player) {
        if (plugin.getReputationService() == null) return "neutral";
        return plugin.getReputationService().getReputationTier(player.getUniqueId()).name().toLowerCase();
    }

    /**
     * Get a player's reputation score.
     */
    public int getPlayerReputationScore(@NotNull Player player) {
        if (plugin.getReputationService() == null) return 0;
        return plugin.getReputationService().getPlayerReputation(player.getUniqueId());
    }

    /**
     * Adjust a player's reputation.
     */
    public void adjustPlayerReputation(@NotNull Player player, int amount) {
        if (plugin.getReputationService() != null) {
            plugin.getReputationService().addReputationPoints(player.getUniqueId(), amount);
        }
    }

    // ===== HOOK REGISTRATION API =====

    /**
     * Register a hook for trade completion events.
     */
    public void registerTradeHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.TradeEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerTradeHook(hook);
        }
    }

    /**
     * Register a hook for villager level up events.
     */
    public void registerLevelUpHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.LevelUpEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerLevelUpHook(hook);
        }
    }

    /**
     * Register a hook for stock change events.
     */
    public void registerStockHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.StockEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerStockHook(hook);
        }
    }

    // ===== UTILITY METHODS =====

    /**
     * Get the plugin version.
     */
    @NotNull
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    /**
     * Check if the plugin is enabled.
     */
    public boolean isPluginEnabled() {
        return plugin.isEnabled();
    }

    /**
     * Get cache statistics for debugging.
     */
    @NotNull
    public Map<String, Object> getCacheStatistics() {
        return plugin.getTradeService().getCacheStatistics();
    }
}