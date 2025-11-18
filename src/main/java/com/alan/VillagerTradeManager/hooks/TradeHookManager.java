package com.alan.VillagerTradeManager.hooks;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Manager for external hooks that allow other plugins to listen to trade events.
 * Provides a programmatic way for plugins to register callbacks for trade events.
 */
public class TradeHookManager {

    private final VillagerTradeManager plugin;
    private final List<Consumer<TradeEventData>> tradeHooks;
    private final List<Consumer<LevelUpEventData>> levelUpHooks;
    private final List<Consumer<StockEventData>> stockHooks;

    public TradeHookManager(VillagerTradeManager plugin) {
        this.plugin = plugin;
        this.tradeHooks = new ArrayList<>();
        this.levelUpHooks = new ArrayList<>();
        this.stockHooks = new ArrayList<>();
    }

    /**
     * Register a hook for trade completion events.
     * @param hook The callback to execute when a trade is completed
     */
    public void registerTradeHook(Consumer<TradeEventData> hook) {
        synchronized (tradeHooks) {
            tradeHooks.add(hook);
        }
    }

    /**
     * Register a hook for villager level up events.
     * @param hook The callback to execute when a villager levels up
     */
    public void registerLevelUpHook(Consumer<LevelUpEventData> hook) {
        synchronized (levelUpHooks) {
            levelUpHooks.add(hook);
        }
    }

    /**
     * Register a hook for stock change events.
     * @param hook The callback to execute when stock levels change
     */
    public void registerStockHook(Consumer<StockEventData> hook) {
        synchronized (stockHooks) {
            stockHooks.add(hook);
        }
    }

    /**
     * Unregister a trade hook.
     * @param hook The hook to remove
     */
    public void unregisterTradeHook(Consumer<TradeEventData> hook) {
        synchronized (tradeHooks) {
            tradeHooks.remove(hook);
        }
    }

    /**
     * Unregister a level up hook.
     * @param hook The hook to remove
     */
    public void unregisterLevelUpHook(Consumer<LevelUpEventData> hook) {
        synchronized (levelUpHooks) {
            levelUpHooks.remove(hook);
        }
    }

    /**
     * Unregister a stock hook.
     * @param hook The hook to remove
     */
    public void unregisterStockHook(Consumer<StockEventData> hook) {
        synchronized (stockHooks) {
            stockHooks.remove(hook);
        }
    }

    /**
     * Fire trade completion event to all registered hooks.
     * This method is called internally when a trade is completed.
     */
    public void fireTradeEvent(Player player, Villager villager, MerchantRecipe recipe,
                             ItemStack result, int tradeTier, double xpAwarded) {
        TradeEventData eventData = new TradeEventData(player, villager, recipe, result,
                                                    tradeTier, xpAwarded);

        List<Consumer<TradeEventData>> hooksCopy;
        synchronized (tradeHooks) {
            hooksCopy = new ArrayList<>(tradeHooks);
        }

        for (Consumer<TradeEventData> hook : hooksCopy) {
            try {
                hook.accept(eventData);
            } catch (Exception e) {
                plugin.getLogger().warning("Exception in trade hook: " + e.getMessage());
            }
        }
    }

    /**
     * Fire level up event to all registered hooks.
     * This method is called internally when a villager levels up.
     */
    public void fireLevelUpEvent(Villager villager, int oldLevel, int newLevel,
                               int xpEarned, int totalXpEarned) {
        LevelUpEventData eventData = new LevelUpEventData(villager, oldLevel, newLevel,
                                                        xpEarned, totalXpEarned);

        List<Consumer<LevelUpEventData>> hooksCopy;
        synchronized (levelUpHooks) {
            hooksCopy = new ArrayList<>(levelUpHooks);
        }

        for (Consumer<LevelUpEventData> hook : hooksCopy) {
            try {
                hook.accept(eventData);
            } catch (Exception e) {
                plugin.getLogger().warning("Exception in level up hook: " + e.getMessage());
            }
        }
    }

    /**
     * Fire stock change event to all registered hooks.
     * This method is called internally when stock levels change.
     */
    public void fireStockEvent(Villager villager, String profession, String tradeId,
                             int oldStock, int newStock, String changeReason) {
        StockEventData eventData = new StockEventData(villager, profession, tradeId,
                                                    oldStock, newStock, changeReason);

        List<Consumer<StockEventData>> hooksCopy;
        synchronized (stockHooks) {
            hooksCopy = new ArrayList<>(stockHooks);
        }

        for (Consumer<StockEventData> hook : hooksCopy) {
            try {
                hook.accept(eventData);
            } catch (Exception e) {
                plugin.getLogger().warning("Exception in stock hook: " + e.getMessage());
            }
        }
    }

    /**
     * Get the number of registered trade hooks.
     */
    public int getTradeHookCount() {
        synchronized (tradeHooks) {
            return tradeHooks.size();
        }
    }

    /**
     * Get the number of registered level up hooks.
     */
    public int getLevelUpHookCount() {
        synchronized (levelUpHooks) {
            return levelUpHooks.size();
        }
    }

    /**
     * Get the number of registered stock hooks.
     */
    public int getStockHookCount() {
        synchronized (stockHooks) {
            return stockHooks.size();
        }
    }

    /**
     * Clear all registered hooks.
     */
    public void clearAllHooks() {
        synchronized (tradeHooks) {
            tradeHooks.clear();
        }
        synchronized (levelUpHooks) {
            levelUpHooks.clear();
        }
        synchronized (stockHooks) {
            stockHooks.clear();
        }
    }
}