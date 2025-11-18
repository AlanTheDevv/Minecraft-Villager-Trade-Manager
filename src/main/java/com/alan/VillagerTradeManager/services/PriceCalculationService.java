package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Service for calculating dynamic prices based on player reputation and demand.
 * Implements demand-based pricing adjustments.
 */
public class PriceCalculationService {

    private final VillagerTradeManager plugin;
    private final ReputationService reputationService;
    private final SettingsService settingsService;

    // Demand tracking - maps trade keys to recent usage counts
    private final Map<String, DemandData> tradeDemand = new ConcurrentHashMap<>();
    private static final long DEMAND_WINDOW_MS = 3600000L; // 1 hour
    private static final int MAX_DEMAND_ENTRIES = 10000;


    // Demand-based pricing multipliers (loaded from config)
    private double lowDemandMultiplier = 0.9;
    private double normalDemandMultiplier = 1.0;
    private double highDemandMultiplier = 1.15;
    private double veryHighDemandMultiplier = 1.3;

    // Demand thresholds (loaded from config)
    private int lowDemandThreshold = 1;
    private int highDemandThreshold = 5;
    private int veryHighDemandThreshold = 10;

    public PriceCalculationService(VillagerTradeManager plugin, ReputationService reputationService, SettingsService settingsService) {
        this.plugin = plugin;
        this.reputationService = reputationService;
        this.settingsService = settingsService;

        // Load configuration values
        loadConfiguration();

        // Start demand cleanup task
        startDemandCleanupTask();
    }

    /**
     * Loads configuration values from the plugin config.
     */
    private void loadConfiguration() {
        // Load demand thresholds
        lowDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.low_threshold", 1);
        highDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.high_threshold", 5);
        veryHighDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.very_high_threshold", 10);

        // Load demand multipliers
        lowDemandMultiplier = plugin.getConfig().getDouble("price_dynamics.demand_tracking.multipliers.low_demand", 0.9);
        normalDemandMultiplier = plugin.getConfig().getDouble("price_dynamics.demand_tracking.multipliers.normal_demand", 1.0);
        highDemandMultiplier = plugin.getConfig().getDouble("price_dynamics.demand_tracking.multipliers.high_demand", 1.15);
        veryHighDemandMultiplier = plugin.getConfig().getDouble("price_dynamics.demand_tracking.multipliers.very_high_demand", 1.3);

        if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
            plugin.getLogger().fine("Loaded price dynamics configuration: " +
                "thresholds=[" + lowDemandThreshold + "," + highDemandThreshold + "," + veryHighDemandThreshold + "], " +
                "multipliers=[" + lowDemandMultiplier + "," + normalDemandMultiplier + "," +
                highDemandMultiplier + "," + veryHighDemandMultiplier + "]");
        }
    }

    /**
     * Calculates the dynamic price for a trade based on player reputation and demand.
     */
    public int calculateDynamicPrice(Player player, MerchantRecipe recipe, String profession, String tradeId) {
        if (!isPriceDynamicsEnabled()) {
            return getBasePrice(recipe);
        }

        double finalMultiplier = 1.0;

        // Apply reputation-based pricing
        if (isReputationPricingEnabled()) {
            ReputationService.ReputationTier tier = reputationService.getReputationTier(player);
            finalMultiplier *= tier.getPriceMultiplier();

            if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
                plugin.getLogger().fine("Applied reputation multiplier for " + player.getName() +
                    ": " + tier.getDisplayName() + " (" + String.format("%.2f", tier.getPriceMultiplier()) + "x)");
            }
        }


        // Apply demand-based pricing
        if (isDemandPricingEnabled() && tradeId != null) {
            double demandMultiplier = calculateDemandMultiplier(profession, tradeId);
            finalMultiplier *= demandMultiplier;

            if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
                plugin.getLogger().fine("Applied demand multiplier for " + tradeId +
                    ": " + String.format("%.2f", demandMultiplier) + "x");
            }
        }

        int basePrice = getBasePrice(recipe);
        int finalPrice = (int) Math.max(1, Math.round(basePrice * finalMultiplier));

        if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
            plugin.getLogger().fine("Price calculation for " + player.getName() + " - " + tradeId +
                ": " + basePrice + " -> " + finalPrice + " (multiplier: " + String.format("%.2f", finalMultiplier) + "x)");
        }

        return finalPrice;
    }

    /**
     * Records a trade usage for demand tracking.
     */
    public void recordTradeUsage(String profession, String tradeId) {
        if (!isDemandPricingEnabled() || tradeId == null) {
            return;
        }

        String demandKey = profession + "_" + tradeId;
        long currentTime = System.currentTimeMillis();

        tradeDemand.compute(demandKey, (key, existing) -> {
            if (existing == null) {
                return new DemandData(1, currentTime);
            } else {
                return new DemandData(existing.usageCount + 1, currentTime);
            }
        });

        // Cleanup old entries if we exceed the limit
        if (tradeDemand.size() > MAX_DEMAND_ENTRIES) {
            cleanupOldDemandEntries();
        }
    }

    /**
     * Calculates demand multiplier based on recent trade usage.
     */
    private double calculateDemandMultiplier(String profession, String tradeId) {
        String demandKey = profession + "_" + tradeId;
        DemandData demand = tradeDemand.get(demandKey);

        if (demand == null || isDemandExpired(demand)) {
            return normalDemandMultiplier;
        }

        int usageCount = demand.usageCount;

        if (usageCount <= lowDemandThreshold) {
            return lowDemandMultiplier;
        } else if (usageCount <= highDemandThreshold) {
            return normalDemandMultiplier;
        } else if (usageCount <= veryHighDemandThreshold) {
            return highDemandMultiplier;
        } else {
            return veryHighDemandMultiplier;
        }
    }

    /**
     * Checks if demand data is expired.
     */
    private boolean isDemandExpired(DemandData demand) {
        return System.currentTimeMillis() - demand.lastUpdated > DEMAND_WINDOW_MS;
    }

    /**
     * Gets the base price from a merchant recipe.
     */
    public int getBasePrice(MerchantRecipe recipe) {
        List<ItemStack> ingredients = recipe.getIngredients();
        int totalEmeralds = 0;

        for (ItemStack ingredient : ingredients) {
            if (ingredient.getType() == Material.EMERALD) {
                totalEmeralds += ingredient.getAmount();
            }
        }

        return Math.max(1, totalEmeralds);
    }

    /**
     * Starts the demand cleanup task.
     */
    private void startDemandCleanupTask() {
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            try {
                cleanupOldDemandEntries();
            } catch (Exception e) {
                plugin.getLogger().warning("Error during demand cleanup: " + e.getMessage());
            }
        }, 1200L, 1200L); // Run every minute (1200 ticks)
    }

    /**
     * Cleans up expired demand entries.
     */
    private void cleanupOldDemandEntries() {
        long currentTime = System.currentTimeMillis();
        tradeDemand.entrySet().removeIf(entry ->
            currentTime - entry.getValue().lastUpdated > DEMAND_WINDOW_MS
        );

        if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
            plugin.getLogger().fine("Cleaned up demand entries. Remaining: " + tradeDemand.size());
        }
    }

    /**
     * Gets demand statistics for monitoring.
     */
    public Map<String, Object> getDemandStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDemandEntries", tradeDemand.size());
        stats.put("maxDemandEntries", MAX_DEMAND_ENTRIES);
        stats.put("demandWindowMs", DEMAND_WINDOW_MS);

        // Calculate demand distribution
        int lowDemand = 0, normalDemand = 0, highDemand = 0, veryHighDemand = 0;
        for (DemandData demand : tradeDemand.values()) {
            if (!isDemandExpired(demand)) {
                int count = demand.usageCount;
                if (count <= lowDemandThreshold) lowDemand++;
                else if (count <= highDemandThreshold) normalDemand++;
                else if (count <= veryHighDemandThreshold) highDemand++;
                else veryHighDemand++;
            }
        }

        stats.put("lowDemandTrades", lowDemand);
        stats.put("normalDemandTrades", normalDemand);
        stats.put("highDemandTrades", highDemand);
        stats.put("veryHighDemandTrades", veryHighDemand);

        return stats;
    }

    /**
     * Checks if price dynamics is enabled.
     */
    private boolean isPriceDynamicsEnabled() {
        return settingsService.isPriceDynamicsEnabled();
    }

    /**
     * Checks if reputation-based pricing is enabled.
     */
    private boolean isReputationPricingEnabled() {
        return settingsService.isReputationPricingEnabled();
    }


    /**
     * Checks if demand-based pricing is enabled.
     */
    private boolean isDemandPricingEnabled() {
        return settingsService.isDemandPricingEnabled();
    }

    /**
     * Gets the reputation service.
     */
    public ReputationService getReputationService() {
        return reputationService;
    }

    /**
     * Data class for demand tracking.
     */
    private static class DemandData {
        final int usageCount;
        final long lastUpdated;

        DemandData(int usageCount, long lastUpdated) {
            this.usageCount = usageCount;
            this.lastUpdated = lastUpdated;
        }
    }
}