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

public class VillagerTradeAPI {
    private static VillagerTradeAPI instance;
    private final VillagerTradeManager plugin;

    private VillagerTradeAPI(VillagerTradeManager plugin) {
        this.plugin = plugin;
    }

    @Nullable
    public static VillagerTradeAPI getInstance() {
        if (instance == null) {
            try {
                VillagerTradeManager plugin = (VillagerTradeManager) org.bukkit.Bukkit.getPluginManager()
                        .getPlugin("Minecraft-Villager-Trade-Manager");
                if (plugin != null) {
                    instance = new VillagerTradeAPI(plugin);
                }
            } catch (Exception e) {
                return null;
            }
        }
        return instance;
    }

    @NotNull
    public Map<String, Integer> getCustomPrices() {
        return plugin.getTradeService().getCustomPrices();
    }

    public void setCustomPrice(@NotNull String tradeKey, int price) {
        plugin.getTradeService().setCustomPrice(tradeKey, price);
    }

    public void removeCustomPrice(@NotNull String tradeKey) {
        plugin.getTradeService().removeCustomPrice(tradeKey);
    }

    public boolean isTradeManagementEnabled() {
        return plugin.getTradeService().isTradeManagementEnabled();
    }

    public int getVillagerLevel(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getCurrentLevel();
        } catch (Exception e) {
            return 1;
        }
    }

    public int getVillagerXP(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getCurrentXp();
        } catch (Exception e) {
            return 0;
        }
    }

    public int getVillagerTotalXP(@NotNull Villager villager) {
        try {
            return plugin.getVillagerLevelService().getVillagerProgression(villager).getTotalXpEarned();
        } catch (Exception e) {
            return 0;
        }
    }

    public void setVillagerLevel(@NotNull Villager villager, int level) {
        try {
            plugin.getVillagerLevelService().setVillagerLevel(villager, level);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to set villager level: " + e.getMessage());
        }
    }

    public void awardVillagerXP(@NotNull Villager villager, int xpAmount) {
        try {
            plugin.getVillagerLevelService().addVillagerXp(villager, xpAmount);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to award villager XP: " + e.getMessage());
        }
    }

    public int getTradeStock(@NotNull Villager villager, @NotNull String profession, @NotNull String tradeId) {
        if (plugin.getStockService() == null)
            return -1;
        return plugin.getStockService().getCurrentStock(villager, profession, tradeId);
    }

    public void setTradeStock(@NotNull Villager villager, @NotNull String profession,
            @NotNull String tradeId, int stockLevel) {
        if (plugin.getStockService() != null) {
            plugin.getStockService().setMaxStock(villager, profession, tradeId, stockLevel);
        }
    }

    public boolean isTradeAvailable(@NotNull Villager villager, @NotNull String profession, @NotNull String tradeId) {
        if (plugin.getStockService() == null)
            return true;
        return plugin.getStockService().isTradeAvailable(villager, profession, tradeId);
    }

    @NotNull
    public String getPlayerReputationTier(@NotNull Player player) {
        if (plugin.getReputationService() == null)
            return "neutral";
        return plugin.getReputationService().getReputationTier(player.getUniqueId()).name().toLowerCase();
    }

    public int getPlayerReputationScore(@NotNull Player player) {
        if (plugin.getReputationService() == null)
            return 0;
        return plugin.getReputationService().getPlayerReputation(player.getUniqueId());
    }

    public void adjustPlayerReputation(@NotNull Player player, int amount) {
        if (plugin.getReputationService() != null) {
            plugin.getReputationService().addReputationPoints(player.getUniqueId(), amount);
        }
    }

    public void registerTradeHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.TradeEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerTradeHook(hook);
        }
    }

    public void registerLevelUpHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.LevelUpEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerLevelUpHook(hook);
        }
    }

    public void registerStockHook(@NotNull Consumer<com.alan.VillagerTradeManager.hooks.StockEventData> hook) {
        if (plugin.getTradeHookManager() != null) {
            plugin.getTradeHookManager().registerStockHook(hook);
        }
    }

    @NotNull
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    public boolean isPluginEnabled() {
        return plugin.isEnabled();
    }

    @NotNull
    public Map<String, Object> getCacheStatistics() {
        return plugin.getTradeService().getCacheStatistics();
    }
}