package com.alan.VillagerTradeManager.services;
import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.potion.PotionEffectType;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
public class PriceCalculationService {
    private final VillagerTradeManager plugin;
    private final ReputationService reputationService;
    private final SettingsService settingsService;
    private final TaskScheduler taskScheduler;
    private final Map<String, DemandData> tradeDemand = new ConcurrentHashMap<>();
    private static final long DEMAND_WINDOW_MS = 3600000L; 
    private static final int MAX_DEMAND_ENTRIES = 10000;
    private double lowDemandMultiplier = 0.9;
    private double normalDemandMultiplier = 1.0;
    private double highDemandMultiplier = 1.15;
    private double veryHighDemandMultiplier = 1.3;
    private int lowDemandThreshold = 1;
    private int highDemandThreshold = 5;
    private int veryHighDemandThreshold = 10;
    public PriceCalculationService(VillagerTradeManager plugin, ReputationService reputationService, SettingsService settingsService, TaskScheduler taskScheduler) {
        this.plugin = plugin;
        this.reputationService = reputationService;
        this.settingsService = settingsService;
        this.taskScheduler = taskScheduler;
        loadConfiguration();
        startDemandCleanupTask();
    }
    private void loadConfiguration() {
        lowDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.low_threshold", 1);
        highDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.high_threshold", 5);
        veryHighDemandThreshold = plugin.getConfig().getInt("price_dynamics.demand_tracking.very_high_threshold", 10);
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
    public int calculateDynamicPrice(Player player, MerchantRecipe recipe, String profession, String tradeId) {
        if (!isPriceDynamicsEnabled()) {
            return getBasePrice(recipe);
        }
        double finalMultiplier = 1.0;
        if (isReputationPricingEnabled()) {
            ReputationService.ReputationTier tier = reputationService.getReputationTier(player);
            finalMultiplier *= tier.getPriceMultiplier();
            if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
                plugin.getLogger().fine("Applied reputation multiplier for " + player.getName() +
                    ": " + tier.getDisplayName() + " (" + String.format("%.2f", tier.getPriceMultiplier()) + "x)");
            }
        }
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
        if (tradeDemand.size() > MAX_DEMAND_ENTRIES) {
            cleanupOldDemandEntries();
        }
    }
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
    private boolean isDemandExpired(DemandData demand) {
        return System.currentTimeMillis() - demand.lastUpdated > DEMAND_WINDOW_MS;
    }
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
    private void startDemandCleanupTask() {
        taskScheduler.runAsyncRepeating(() -> {
            try {
                cleanupOldDemandEntries();
            } catch (Exception e) {
                plugin.getLogger().warning("Error during demand cleanup: " + e.getMessage());
            }
        }, 1200L, 1200L);
    }
    private void cleanupOldDemandEntries() {
        long currentTime = System.currentTimeMillis();
        tradeDemand.entrySet().removeIf(entry ->
            currentTime - entry.getValue().lastUpdated > DEMAND_WINDOW_MS
        );
        if (plugin.getConfig().getBoolean("logging.debug_price_dynamics", false)) {
            plugin.getLogger().fine("Cleaned up demand entries. Remaining: " + tradeDemand.size());
        }
    }
    public Map<String, Object> getDemandStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDemandEntries", tradeDemand.size());
        stats.put("maxDemandEntries", MAX_DEMAND_ENTRIES);
        stats.put("demandWindowMs", DEMAND_WINDOW_MS);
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
    private boolean isPriceDynamicsEnabled() {
        return settingsService.isPriceDynamicsEnabled();
    }
    private boolean isReputationPricingEnabled() {
        return settingsService.isReputationPricingEnabled();
    }
    private boolean isDemandPricingEnabled() {
        return settingsService.isDemandPricingEnabled();
    }
    public ReputationService getReputationService() {
        return reputationService;
    }
    private static class DemandData {
        final int usageCount;
        final long lastUpdated;
        DemandData(int usageCount, long lastUpdated) {
            this.usageCount = usageCount;
            this.lastUpdated = lastUpdated;
        }
    }
}