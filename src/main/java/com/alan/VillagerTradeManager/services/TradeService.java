package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.cache.AdaptiveCache;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.exception.VillagerTradeException;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import com.alan.VillagerTradeManager.services.ReputationService;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.potion.PotionEffectType;

import java.io.*;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class TradeService {

    private final VillagerTradeManager plugin;
    private final SettingsService settingsService;
    private final DynamicTradeDetector dynamicTradeDetector;
    private final DynamicTradeStorageService dynamicTradeStorage;
    private final PerformanceMonitorService performanceMonitor;
    private final VillagerLevelService villagerLevelService;
    private final StockService stockService;
    private final PriceCalculationService priceCalculationService;
    private boolean tradeManagementEnabled;
    private boolean hasHeroOfTheVillageEffect = true;
    private boolean hasRaidEvents = true;
    private Map<String, Integer> customPrices = new ConcurrentHashMap<>();
    private static final int MAX_CUSTOM_PRICES_SIZE = 10000;

    private final Map<UUID, VillagerCacheEntry> villagerCache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> playerCacheTimestamps = new ConcurrentHashMap<>();
    private static final long CACHE_TIMEOUT_MS = 60000L;
    private static final int MAX_VILLAGER_CACHE_SIZE = 2000;
    private static final int MAX_PLAYER_CACHE_SIZE = 500;

    private static final int VILLAGER_CACHE_CLEANUP_BATCH_SIZE = 50;
    private static final int PLAYER_CACHE_CLEANUP_BATCH_SIZE = 25;

    private final AdaptiveCache<String, DynamicTradeDetector.DetectedTrade> detectedTradeCache = new AdaptiveCache<>(
            100, 2000, 85.0, 60000, 0.2);

    private static class VillagerCacheEntry {
        final UUID villagerId;
        final org.bukkit.Location location;
        final long lastProcessed;

        VillagerCacheEntry(UUID villagerId, org.bukkit.Location location) {
            this.villagerId = villagerId;
            this.location = location;
            this.lastProcessed = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - lastProcessed > CACHE_TIMEOUT_MS;
        }

        boolean isWithinRadius(org.bukkit.Location playerLocation, int radius) {

            if (!location.getWorld().equals(playerLocation.getWorld())) {
                return false;
            }
            return location.distance(playerLocation) <= radius;
        }
    }

    public TradeService(VillagerTradeManager plugin, SettingsService settingsService,
            DynamicTradeStorageService dynamicTradeStorage, PerformanceMonitorService performanceMonitor,
            StockService stockService, ReputationService reputationService) {
        this.plugin = plugin;
        this.settingsService = settingsService;
        this.dynamicTradeStorage = dynamicTradeStorage;
        this.performanceMonitor = performanceMonitor;
        this.stockService = stockService;
        this.villagerLevelService = plugin.getVillagerLevelService();
        this.dynamicTradeDetector = new DynamicTradeDetector(new TradeRegistry(), new SimpleTradeMapper(),
                performanceMonitor, plugin.getLogger());
        this.priceCalculationService = new PriceCalculationService(plugin, reputationService, settingsService);

        this.tradeManagementEnabled = settingsService.isTradeManagementEnabled();

        try {
            detectServerCapabilities();
        } catch (Exception e) {

            plugin.getLogger().info("Server capability detection failed, using defaults");
        }
    }

    private void detectServerCapabilities() {

        try {
            PotionEffectType.HERO_OF_THE_VILLAGE.getClass();
        } catch (NoSuchFieldError e) {
            hasHeroOfTheVillageEffect = false;
            plugin.getLogger().info("Hero of the Village effect not available on this server version");
        }

        try {
            Class.forName("org.bukkit.event.raid.RaidFinishEvent");
        } catch (ClassNotFoundException e) {
            hasRaidEvents = false;
            plugin.getLogger().info("Raid events not available on this server version");
        }
    }

    private boolean validateVillagerForProcessing(Villager villager) {

        if (villager == null || !villager.isValid()) {
            return false;
        }

        if (!tradeManagementEnabled) {
            if (plugin != null && plugin.getConfig() != null
                    && plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Trade management disabled, skipping villager: " + villager.getUniqueId());
            }
            return false;
        }

        return true;
    }

    private void processVillagerRecipes(Villager villager, List<MerchantRecipe> recipes, boolean[] modified,
            Map<MerchantRecipe, Integer> originalUses, String profession, Map<MerchantRecipe, String> recipeTradeIds) {
        for (MerchantRecipe recipe : villager.getRecipes()) {
            originalUses.put(recipe, getRecipeUses(recipe));

            // Store trade ID for each recipe
            ItemStack result = recipe.getResult();
            List<ItemStack> ingredients = recipe.getIngredients();
            String recipeTradeId = TradeRegistry.identifyTrade(profession, result, ingredients);
            if (recipeTradeId == null) {
                // Try dynamic detection
                String cacheKey = generateTradeCacheKey(profession, villager.getVillagerLevel(), ingredients, result);
                DynamicTradeDetector.DetectedTrade cachedTrade = getCachedDetectedTrade(cacheKey);
                if (cachedTrade != null) {
                    recipeTradeId = cachedTrade.getTradeId();
                }
            }
            recipeTradeIds.put(recipe, recipeTradeId);
        }

        for (MerchantRecipe recipe : villager.getRecipes()) {
            ItemStack result = recipe.getResult();
            List<ItemStack> ingredients = recipe.getIngredients();

            String tradeId = TradeRegistry.identifyTrade(profession, result, ingredients);
            String priceKey = null;
            Integer customPrice = null;

            if (tradeId != null) {

                priceKey = profession + "_" + tradeId;
                customPrice = customPrices.get(priceKey);
            } else {

                String cacheKey = generateTradeCacheKey(profession, villager.getVillagerLevel(), ingredients, result);
                DynamicTradeDetector.DetectedTrade cachedTrade = getCachedDetectedTrade(cacheKey);

                if (cachedTrade != null) {

                    tradeId = cachedTrade.getTradeId();
                    priceKey = profession + "_" + tradeId;
                    customPrice = customPrices.get(priceKey);
                } else {

                    DynamicTradeDetector.DetectedTrade detectedTrade = dynamicTradeDetector.detectTrade(villager,
                            recipe);
                    if (detectedTrade != null) {
                        tradeId = detectedTrade.getTradeId();
                        priceKey = profession + "_" + tradeId;
                        customPrice = customPrices.get(priceKey);

                        cacheDetectedTrade(cacheKey, detectedTrade);

                        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                            plugin.getLogger().fine("Dynamically detected trade: " + tradeId + " (" +
                                    detectedTrade.getSimpleName() + ") for villager: " + villager.getUniqueId());
                        }
                    }
                }
            }

            // Apply trade enhancement checks
            if (tradeId != null && plugin.getTradeEnhancementService() != null) {
                Player nearestPlayer = findNearestPlayer(villager);
                Map<String, Object> context = new HashMap<>();

                if (plugin.getTradeEnhancementService().isEnhancementsEnabled()) {
                    // Check prerequisites
                    if (!plugin.getTradeEnhancementService().arePrerequisitesMet(tradeId, nearestPlayer, villager, context)) {
                        List<String> unmet = plugin.getTradeEnhancementService().getUnmetPrerequisites(tradeId, nearestPlayer, villager, context);
                        if (nearestPlayer != null) {
                            nearestPlayer.sendMessage("§cPrerequisites not met for this trade:");
                            unmet.forEach(desc -> nearestPlayer.sendMessage("§7- " + desc));
                        }
                        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                            plugin.getLogger().fine("Skipped trade " + tradeId + " due to unmet prerequisites for villager: " + villager.getUniqueId());
                        }
                        continue;
                    }

                    // Check randomization
                    boolean available = plugin.getTradeEnhancementService().isTradeRandomlyAvailable(tradeId, nearestPlayer, villager);
                    if (!available) {
                        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                            plugin.getLogger().fine("Trade " + tradeId + " randomly unavailable for villager: " + villager.getUniqueId());
                        }
                        continue;
                    }
                }
            }

            boolean isBanned = result != null && settingsService.isItemBanned(result.getType());

            if (isBanned) {

                if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                    plugin.getLogger()
                            .fine("Skipped banned trade: " + tradeId + " for villager: " + villager.getUniqueId());
                }
                continue;
            }

            // Check if trade is available based on villager level
            if (villagerLevelService != null && !isTradeAvailableForLevel(villager, tradeId)) {
                if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                    plugin.getLogger().fine("Skipped unavailable trade: " + tradeId + " for villager level " +
                            villager.getVillagerLevel() + " (id: " + villager.getUniqueId() + ")");
                }
                continue;
            }

            // Check if trade is available based on stock levels
            if (stockService != null && !stockService.isTradeAvailable(villager, profession, tradeId)) {
                if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                    plugin.getLogger().fine(
                            "Skipped out-of-stock trade: " + tradeId + " for villager: " + villager.getUniqueId());
                }
                continue;
            }

            // Apply dynamic pricing if enabled
            if (tradeId != null) {
                // Find the nearest player for reputation-based pricing
                Player nearestPlayer = findNearestPlayer(villager);
                int dynamicPrice = (nearestPlayer != null)
                        ? priceCalculationService.calculateDynamicPrice(nearestPlayer, recipe, profession, tradeId)
                        : calculateBasePrice(recipe);

                // Record trade usage for demand tracking
                priceCalculationService.recordTradeUsage(profession, tradeId);

                MerchantRecipe customRecipe = createCustomTradeRecipe(recipe, dynamicPrice);
                if (customRecipe != null) {
                    recipes.add(customRecipe);
                    modified[0] = true;
                    continue;
                }
            } else if (customPrice != null && tradeId != null) {
                // Fallback to static custom prices if dynamic pricing is disabled
                MerchantRecipe customRecipe = createCustomTradeRecipe(recipe, customPrice);
                if (customRecipe != null) {
                    recipes.add(customRecipe);
                    modified[0] = true;
                    continue;
                }
            }

            if (result.getType() == Material.ENCHANTED_BOOK && result.hasItemMeta()) {

                MerchantRecipe customRecipe = createCustomEnchantedBookRecipe(recipe);
                if (customRecipe != null) {
                    recipes.add(customRecipe);
                    modified[0] = true;
                    continue;
                }
            }

            MerchantRecipe neutralizedRecipe = createNeutralizedRecipe(recipe);
            if (neutralizedRecipe != null) {
                recipes.add(neutralizedRecipe);
                modified[0] = true;
            } else {
                recipes.add(recipe);
            }
        }
    }

    private void updateVillagerRecipes(Villager villager, List<MerchantRecipe> recipes, boolean modified,
            Map<MerchantRecipe, Integer> originalUses, String profession, Map<MerchantRecipe, String> recipeTradeIds) {

        if (modified) {
            villager.setRecipes(recipes);
            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger()
                        .fine("Modified " + recipes.size() + " trades for villager: " + villager.getUniqueId());
            }
        }

        // Award XP for completed trades
        awardXpForCompletedTrades(villager, profession, originalUses, recipeTradeIds);
    }

    /**
     * Awards XP to the villager for completed trades by comparing original and
     * current uses.
     */
    private void awardXpForCompletedTrades(Villager villager, String profession,
            Map<MerchantRecipe, Integer> originalUses, Map<MerchantRecipe, String> recipeTradeIds) {
        if (villagerLevelService == null) {
            return;
        }

        try {
            // Compare current uses with original uses to detect completed trades
            for (MerchantRecipe recipe : villager.getRecipes()) {
                Integer originalUseCount = originalUses.get(recipe);
                if (originalUseCount != null) {
                    int currentUseCount = getRecipeUses(recipe);
                    int completedTrades = currentUseCount - originalUseCount;

                    if (completedTrades > 0) {
                        // Determine trade tier based on villager level and recipe position
                        int tradeTier = determineTradeTier(villager, recipe);

                        // Get trade ID for this recipe
                        String recipeTradeId = recipeTradeIds.get(recipe);

                        // Record trade usage in stock service
                        if (stockService != null && recipeTradeId != null) {
                            for (int i = 0; i < completedTrades; i++) {
                                stockService.recordTradeUsage(villager, profession, recipeTradeId);
                            }
                        }

                        // Award XP for each completed trade
                        for (int i = 0; i < completedTrades; i++) {
                            villagerLevelService.awardXpForTrade(villager, tradeTier);
                        }

                        // Fire trade completion hook
                        if (plugin.getTradeHookManager() != null && recipeTradeId != null) {
                            ItemStack result = recipe.getResult();
                            plugin.getTradeHookManager().fireTradeEvent(
                                    null, // No player context in this method
                                    villager,
                                    recipe,
                                    result,
                                    tradeTier,
                                    tradeTier * completedTrades // XP reward based on trade tier
                            );
                        }

                        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                            plugin.getLogger().fine("Awarded XP for " + completedTrades + " completed trades (tier " +
                                    tradeTier + ") for villager: " + villager.getUniqueId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to award XP for completed trades: " + e.getMessage());
        }
    }

    /**
     * Determines the trade tier based on villager level and recipe characteristics.
     */
    private int determineTradeTier(Villager villager, MerchantRecipe recipe) {
        int villagerLevel = villager.getVillagerLevel();

        // Basic tier determination based on villager level
        if (villagerLevel <= 1)
            return 1; // Novice
        if (villagerLevel <= 2)
            return 2; // Apprentice
        if (villagerLevel <= 3)
            return 3; // Journeyman
        if (villagerLevel <= 4)
            return 4; // Expert

        return 5; // Master
    }

    /**
     * Checks if a trade is available for the villager's current level.
     */
    private boolean isTradeAvailableForLevel(Villager villager, String tradeId) {
        if (villagerLevelService == null) {
            return true; // If level service is disabled, all trades are available
        }

        try {
            // Extract trade tier from trade ID or determine from villager level
            int tradeTier = extractTradeTierFromId(tradeId);
            return villagerLevelService.isTradeTierAvailable(villager, tradeTier);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to check trade availability for " + tradeId + ": " + e.getMessage());
            return true; // Default to available on error
        }
    }

    /**
     * Extracts trade tier from trade ID.
     * This is a simplified implementation - in a real system, you'd have a proper
     * mapping.
     */
    private int extractTradeTierFromId(String tradeId) {
        if (tradeId == null)
            return 1;

        // Simple heuristic: higher numbers in trade ID might indicate higher tiers
        // This could be improved with a proper trade registry mapping
        if (tradeId.contains("master") || tradeId.contains("5"))
            return 5;
        if (tradeId.contains("expert") || tradeId.contains("4"))
            return 4;
        if (tradeId.contains("journeyman") || tradeId.contains("3"))
            return 3;
        if (tradeId.contains("apprentice") || tradeId.contains("2"))
            return 2;

        return 1; // Default to novice
    }

    public void processVillagerTrades(Villager villager) {

        if (!validateVillagerForProcessing(villager)) {
            return;
        }

        // Quick optimization: Skip processing if villager was processed recently and
        // recipes haven't changed
        UUID villagerId = villager.getUniqueId();
        VillagerCacheEntry cacheEntry = villagerCache.get(villagerId);
        if (cacheEntry != null && !cacheEntry.isExpired()) {
            // Check if recipes have actually changed by comparing count and basic structure
            List<MerchantRecipe> currentRecipes = villager.getRecipes();
            if (currentRecipes != null && currentRecipes.size() > 0) {
                // Simple heuristic: if recipe count is same and first recipe result matches,
                // likely unchanged
                MerchantRecipe firstRecipe = currentRecipes.get(0);
                if (firstRecipe != null && firstRecipe.getResult() != null) {
                    // Skip processing for recently cached villagers to reduce server load
                    if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                        plugin.getLogger().fine("Skipping trade processing for cached villager: " + villagerId);
                    }
                    return;
                }
            }
        }

        long startTime = System.currentTimeMillis();
        List<MerchantRecipe> recipes = new ArrayList<>();
        boolean[] modified = { false };
        Map<MerchantRecipe, Integer> originalUses = new HashMap<>();
        String profession = getVillagerProfession(villager);
        Map<MerchantRecipe, String> recipeTradeIds = new HashMap<>();

        try {

            processVillagerRecipes(villager, recipes, modified, originalUses, profession, recipeTradeIds);

            updateVillagerRecipes(villager, recipes, modified[0], originalUses, profession, recipeTradeIds);

            long duration = System.currentTimeMillis() - startTime;
            if (plugin.getConfig().getBoolean("logging.debug_trades", false) && duration > 10) {
                plugin.getLogger()
                        .info("Trade processing took " + duration + "ms for villager: " + villager.getUniqueId());
            }

        } catch (Exception e) {

            plugin.getLogger().severe("Unexpected error processing trades for villager " + villager.getUniqueId() + ": "
                    + e.getMessage());
            if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                plugin.getLogger().severe("Stack trace for trade processing failure: " + e.getClass().getSimpleName()
                        + ": " + e.getMessage());
                for (StackTraceElement element : e.getStackTrace()) {
                    plugin.getLogger().severe("  at " + element.toString());
                }
            }
        }
    }

    private String generateTradeCacheKey(String profession, int level, List<ItemStack> ingredients, ItemStack result) {
        StringBuilder key = new StringBuilder();
        key.append(profession).append("_").append(level).append("_");

        ingredients.stream()
                .map(this::itemToSimpleString)
                .sorted()
                .forEach(s -> key.append(s).append(","));

        key.append("_").append(itemToSimpleString(result));
        return key.toString();
    }

    private String itemToSimpleString(ItemStack item) {
        if (item == null)
            return "null";
        return item.getType().name() + ":" + item.getAmount();
    }

    private DynamicTradeDetector.DetectedTrade getCachedDetectedTrade(String cacheKey) {

        return detectedTradeCache.get(cacheKey);
    }

    private void cacheDetectedTrade(String cacheKey, DynamicTradeDetector.DetectedTrade trade) {

        detectedTradeCache.put(cacheKey, trade);
    }

    private MerchantRecipe createCustomEnchantedBookRecipe(MerchantRecipe originalRecipe) {
        ItemStack result = originalRecipe.getResult();

        String enchantKey = "enchanted_book";

        if (result.hasItemMeta() && result.getItemMeta() instanceof EnchantmentStorageMeta) {
            EnchantmentStorageMeta meta = (EnchantmentStorageMeta) result.getItemMeta();
            if (meta.hasStoredEnchants()) {

                Map.Entry<Enchantment, Integer> firstEnchant = meta.getStoredEnchants().entrySet().iterator().next();
                String enchantName = getEnchantmentKey(firstEnchant.getKey());
                int level = firstEnchant.getValue();
                enchantKey = "enchanted_book_" + enchantName + "_" + level;
            }
        }

        int emeraldCost = Math.min(customPrices.getOrDefault(enchantKey, 15), 64);

        MerchantRecipe customRecipe = createMerchantRecipe(
                result,
                getRecipeUses(originalRecipe),
                getRecipeMaxUses(originalRecipe),
                getRecipeHasExperienceReward(originalRecipe),
                getRecipeVillagerExperience(originalRecipe),
                0.0f);

        List<ItemStack> ingredients = new ArrayList<>();

        ItemStack books = new ItemStack(Material.BOOK, 1);
        ingredients.add(books);

        ItemStack emeralds = new ItemStack(Material.EMERALD, emeraldCost);
        ingredients.add(emeralds);

        customRecipe.setIngredients(ingredients);

        setRecipeDemand(customRecipe, 0);
        setRecipeSpecialPrice(customRecipe, 0);
        setRecipePriceMultiplier(customRecipe, 0.0f);

        return customRecipe;
    }

    private MerchantRecipe createNeutralizedRecipe(MerchantRecipe originalRecipe) {
        MerchantRecipe neutralizedRecipe = createMerchantRecipe(
                originalRecipe.getResult(),
                getRecipeUses(originalRecipe),
                getRecipeMaxUses(originalRecipe),
                getRecipeHasExperienceReward(originalRecipe),
                getRecipeVillagerExperience(originalRecipe),
                0.0f);

        neutralizedRecipe.setIngredients(new ArrayList<>(originalRecipe.getIngredients()));

        setRecipeDemand(neutralizedRecipe, 0);
        setRecipeSpecialPrice(neutralizedRecipe, 0);
        setRecipePriceMultiplier(neutralizedRecipe, 0.0f);

        return neutralizedRecipe;
    }

    private MerchantRecipe createCustomTradeRecipe(MerchantRecipe originalRecipe, int emeraldCost) {
        MerchantRecipe customRecipe = createMerchantRecipe(
                originalRecipe.getResult(),
                getRecipeUses(originalRecipe),
                getRecipeMaxUses(originalRecipe),
                getRecipeHasExperienceReward(originalRecipe),
                getRecipeVillagerExperience(originalRecipe),
                0.0f);

        List<ItemStack> ingredients = new ArrayList<>(originalRecipe.getIngredients());

        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack ingredient = ingredients.get(i);
            if (ingredient.getType() == Material.EMERALD) {

                ingredients.set(i, new ItemStack(Material.EMERALD, Math.min(emeraldCost, 64)));
                break;
            }
        }

        customRecipe.setIngredients(ingredients);

        setRecipeDemand(customRecipe, 0);
        setRecipeSpecialPrice(customRecipe, 0);
        setRecipePriceMultiplier(customRecipe, 0.0f);

        return customRecipe;
    }

    private String getVillagerProfession(Villager villager) {

        if (villager.getProfession() == null) {
            return "none";
        }

        try {

            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {

            try {

                org.bukkit.Registry<org.bukkit.entity.Villager.Profession> registry = org.bukkit.Registry.VILLAGER_PROFESSION;
                for (org.bukkit.entity.Villager.Profession prof : registry) {
                    if (prof.equals(villager.getProfession())) {
                        return prof.getKey().getKey().toLowerCase();
                    }
                }

                return villager.getProfession().toString().toLowerCase();
            } catch (Exception ex) {

                return "none";
            }
        }
    }

    public void removeHeroEffect(Player player) {
        if (!tradeManagementEnabled || !hasHeroOfTheVillageEffect)
            return;

        try {
            player.removePotionEffect(PotionEffectType.HERO_OF_THE_VILLAGE);
        } catch (NoSuchMethodError e) {

            try {
                Method removePotionEffectMethod = player.getClass().getMethod("removePotionEffect",
                        PotionEffectType.class);
                removePotionEffectMethod.invoke(player, PotionEffectType.HERO_OF_THE_VILLAGE);
            } catch (Exception ex) {

            }
        }
    }

    @SuppressWarnings("removal")
    public String getEnchantmentKey(Enchantment enchantment) {
        try {
            return enchantment.getKey().getKey();
        } catch (NoSuchMethodError e) {

            return enchantment.getName().toLowerCase();
        }
    }

    private int getRecipeUses(MerchantRecipe recipe) {
        try {
            return recipe.getUses();
        } catch (NoSuchMethodError e) {
            return 0;
        }
    }

    private int getRecipeMaxUses(MerchantRecipe recipe) {
        try {
            return recipe.getMaxUses();
        } catch (NoSuchMethodError e) {
            return 99999;
        }
    }

    private boolean getRecipeHasExperienceReward(MerchantRecipe recipe) {
        try {
            return recipe.hasExperienceReward();
        } catch (NoSuchMethodError e) {
            return false;
        }
    }

    private int getRecipeVillagerExperience(MerchantRecipe recipe) {
        try {
            return recipe.getVillagerExperience();
        } catch (NoSuchMethodError e) {
            return 0;
        }
    }

    private void setRecipeDemand(MerchantRecipe recipe, int demand) {
        try {
            recipe.setDemand(demand);
        } catch (NoSuchMethodError e) {

        }
    }

    private void setRecipeSpecialPrice(MerchantRecipe recipe, int specialPrice) {
        try {
            recipe.setSpecialPrice(specialPrice);
        } catch (NoSuchMethodError e) {

        }
    }

    private void setRecipePriceMultiplier(MerchantRecipe recipe, float multiplier) {
        try {
            recipe.setPriceMultiplier(multiplier);
        } catch (NoSuchMethodError e) {

        }
    }

    private MerchantRecipe createMerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward,
            int villagerExperience, float priceMultiplier) {
        try {
            return new MerchantRecipe(result, uses, maxUses, experienceReward, villagerExperience, priceMultiplier);
        } catch (NoSuchMethodError e) {

            try {
                return new MerchantRecipe(result, uses, maxUses, experienceReward, villagerExperience, priceMultiplier);
            } catch (Exception ex) {

                return new MerchantRecipe(result, maxUses);
            }
        }
    }

    public void saveCustomPricesToFile(File pricesFile) throws DatabaseException {
        try {

            validateFilePath(pricesFile);

            File parentDir = pricesFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }

            if (!pricesFile.exists()) {
                pricesFile.createNewFile();
            }

            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(pricesFile))) {
                oos.writeObject(new HashMap<>(customPrices));
            }
        } catch (IOException e) {
            throw new DatabaseException("Could not save custom prices to file: " + pricesFile.getName(),
                    "saveCustomPricesToFile", "prices_file", e);
        } catch (SecurityException e) {
            throw new DatabaseException("Invalid file path: " + pricesFile.getPath(),
                    "saveCustomPricesToFile", "prices_file", e);
        }
    }

    @SuppressWarnings("unchecked")
    public void loadCustomPricesFromFile(File pricesFile) throws DatabaseException {
        if (!pricesFile.exists()) {
            return;
        }

        try {

            validateFilePath(pricesFile);

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(pricesFile))) {
                Object obj = ois.readObject();
                if (obj instanceof Map) {
                    customPrices = new ConcurrentHashMap<>((Map<String, Integer>) obj);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new DatabaseException("Could not load custom prices from file: " + pricesFile.getName(),
                    "loadCustomPricesFromFile", "prices_file", e);
        } catch (SecurityException e) {
            throw new DatabaseException("Invalid file path: " + pricesFile.getPath(),
                    "loadCustomPricesFromFile", "prices_file", e);
        }
    }

    private void validateFilePath(File file) throws SecurityException {
        if (file == null) {
            throw new SecurityException("File cannot be null");
        }

        try {

            String canonicalPath = file.getCanonicalPath();
            String absolutePath = file.getAbsolutePath();

            if (!canonicalPath.equals(absolutePath)
                    && !canonicalPath.replace('\\', '/').equals(absolutePath.replace('\\', '/'))) {

                File dataFolder = plugin.getDataFolder();
                if (dataFolder != null) {
                    String dataFolderCanonical = dataFolder.getCanonicalPath();
                    if (!canonicalPath.startsWith(dataFolderCanonical)) {
                        throw new SecurityException("File path outside plugin data folder: " + canonicalPath);
                    }
                }
            }

            String path = file.getPath();
            if (path.contains("..") || path.contains("~") || path.startsWith("/") ||
                    (path.length() > 1 && path.charAt(1) == ':'
                            && !path.startsWith(plugin.getDataFolder().getPath()))) {

                File dataFolder = plugin.getDataFolder();
                if (dataFolder != null && !canonicalPath.startsWith(dataFolder.getCanonicalPath())) {
                    throw new SecurityException("Suspicious file path detected: " + path);
                }
            }
        } catch (IOException e) {
            throw new SecurityException("Failed to validate file path: " + e.getMessage(), e);
        }
    }

    public String convertToUserFriendlyFormat(String internalKey) {

        if (internalKey.startsWith("enchanted_book_")) {
            return internalKey.substring(15).replace("_", " ");
        }
        return internalKey;
    }

    public void startTradeMonitor(PlatformService platformService, TaskScheduler taskScheduler) {

        long frequencyTicks = plugin.getConfig().getLong("performance.trade_monitor_frequency", 200L); // Increased from
                                                                                                       // 120L to 200L
                                                                                                       // (10 seconds)
                                                                                                       // to reduce
                                                                                                       // server load
        long initialDelay = 40L;

        taskScheduler.runSyncRepeating(() -> {
            if (!tradeManagementEnabled)
                return;

            if (hasHeroOfTheVillageEffect) {
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    removeHeroEffect(player);
                }
            }

            for (Player player : plugin.getServer().getOnlinePlayers()) {

                platformService.executeRegionSafe(taskScheduler, player.getLocation(), () -> {
                    processPlayerVillagers(player);
                });
            }
        }, initialDelay, frequencyTicks);
    }

    private void processPlayerVillagers(Player player) {
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        int scanRadius = plugin.getConfig().getInt("performance.villager_scan_radius", 32);

        Long lastScanTime = playerCacheTimestamps.get(playerId);
        boolean useCache = lastScanTime != null && (currentTime - lastScanTime) < (CACHE_TIMEOUT_MS / 2);

        if (useCache) {

            Set<UUID> cachedVillagerIds = getCachedVillagersForPlayer(player, scanRadius);
            int processedCount = 0;
            for (UUID villagerId : cachedVillagerIds) {
                Villager villager = getVillagerById(villagerId);
                if (villager != null && isVillagerNearPlayer(villager, player, scanRadius)) {
                    processVillagerTrades(villager);
                    processedCount++;
                }
            }
            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger()
                        .fine("Processed " + processedCount + " cached villagers for player: " + player.getName());
            }
            return;
        }

        playerCacheTimestamps.put(playerId, currentTime);
        List<Villager> nearbyVillagers = new ArrayList<>();

        try {

            nearbyVillagers = player.getNearbyEntities(scanRadius, scanRadius, scanRadius).stream()
                    .filter(entity -> entity instanceof Villager)
                    .map(entity -> (Villager) entity)
                    .collect(java.util.stream.Collectors.toList());
        } catch (NoSuchMethodError e) {

            for (org.bukkit.entity.Entity entity : player.getWorld().getEntities()) {
                if (entity instanceof Villager && entity.getLocation().distance(player.getLocation()) <= scanRadius) {
                    nearbyVillagers.add((Villager) entity);
                }
            }
        }

        for (Villager villager : nearbyVillagers) {
            UUID villagerId = villager.getUniqueId();

            if (villagerCache.size() >= MAX_VILLAGER_CACHE_SIZE) {

                villagerCache.entrySet().removeIf(entry -> entry.getValue().isExpired());

                if (villagerCache.size() >= MAX_VILLAGER_CACHE_SIZE) {
                    Iterator<Map.Entry<UUID, VillagerCacheEntry>> iterator = villagerCache.entrySet().iterator();

                    int toRemove = Math.max(VILLAGER_CACHE_CLEANUP_BATCH_SIZE,
                            villagerCache.size() - MAX_VILLAGER_CACHE_SIZE + VILLAGER_CACHE_CLEANUP_BATCH_SIZE);
                    for (int i = 0; i < toRemove && iterator.hasNext(); i++) {
                        iterator.next();
                        iterator.remove();
                    }
                }
            }

            villagerCache.put(villagerId, new VillagerCacheEntry(villagerId, villager.getLocation().clone()));
            processVillagerTrades(villager);
        }

        if (playerCacheTimestamps.size() >= MAX_PLAYER_CACHE_SIZE) {

            playerCacheTimestamps.entrySet()
                    .removeIf(entry -> System.currentTimeMillis() - entry.getValue() > CACHE_TIMEOUT_MS * 2);
            if (playerCacheTimestamps.size() >= MAX_PLAYER_CACHE_SIZE) {
                Iterator<Map.Entry<UUID, Long>> iterator = playerCacheTimestamps.entrySet().iterator();

                int toRemove = Math.max(PLAYER_CACHE_CLEANUP_BATCH_SIZE,
                        playerCacheTimestamps.size() - MAX_PLAYER_CACHE_SIZE + PLAYER_CACHE_CLEANUP_BATCH_SIZE);
                for (int i = 0; i < toRemove && iterator.hasNext(); i++) {
                    iterator.next();
                    iterator.remove();
                }
            }
        }

        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
            plugin.getLogger().fine(
                    "Scanned and cached " + nearbyVillagers.size() + " villagers for player: " + player.getName());
        }
    }

    private Set<UUID> getCachedVillagersForPlayer(Player player, int radius) {
        Set<UUID> validVillagers = new HashSet<>();
        org.bukkit.Location playerLoc = player.getLocation();

        for (Map.Entry<UUID, VillagerCacheEntry> entry : villagerCache.entrySet()) {
            if (!entry.getValue().isExpired() && entry.getValue().isWithinRadius(playerLoc, radius)) {
                validVillagers.add(entry.getKey());
            }
        }
        return validVillagers;
    }

    private boolean isVillagerNearPlayer(Villager villager, Player player, int radius) {
        if (villager == null || !villager.isValid())
            return false;
        return villager.getLocation().distance(player.getLocation()) <= radius;
    }

    private Villager getVillagerById(UUID villagerId) {

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            org.bukkit.Chunk playerChunk = player.getLocation().getChunk();

            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    org.bukkit.Chunk chunk = player.getWorld().getChunkAt(playerChunk.getX() + x,
                            playerChunk.getZ() + z);
                    if (chunk.isLoaded()) {
                        for (org.bukkit.entity.Entity entity : chunk.getEntities()) {
                            if (entity instanceof Villager && entity.getUniqueId().equals(villagerId)) {
                                return (Villager) entity;
                            }
                        }
                    }
                }
            }
        }

        for (org.bukkit.World world : plugin.getServer().getWorlds()) {
            for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
                for (org.bukkit.entity.Entity entity : chunk.getEntities()) {
                    if (entity instanceof Villager && entity.getUniqueId().equals(villagerId)) {
                        return (Villager) entity;
                    }
                }
            }
        }

        return null;
    }

    public void saveTradeManagementEnabled(boolean enabled) {
        this.tradeManagementEnabled = enabled;
        settingsService.saveSettingToDatabase("trade_management_enabled", String.valueOf(enabled));

        if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
            plugin.getLogger().fine("Persisted trade management enabled state: " + enabled);
        }
    }

    public void persistState() {
        settingsService.setTradeManagementEnabled(tradeManagementEnabled);
        settingsService.saveSettingToDatabase("trade_management_enabled", String.valueOf(tradeManagementEnabled));
    }

    public void shutdown() {
        // Clear all caches to free memory
        villagerCache.clear();
        playerCacheTimestamps.clear();
        detectedTradeCache.clear();
        customPrices.clear();

        plugin.getLogger().info("TradeService caches cleared during shutdown");
    }

    /**
     * Get the DynamicTradeDetector instance for cache management.
     * 
     * @return the DynamicTradeDetector instance
     */
    public DynamicTradeDetector getDynamicTradeDetector() {
        return dynamicTradeDetector;
    }

    public Map<String, Object> getCacheStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("villagerCacheSize", villagerCache.size());
        stats.put("villagerCacheMax", MAX_VILLAGER_CACHE_SIZE);
        stats.put("playerCacheSize", playerCacheTimestamps.size());
        stats.put("playerCacheMax", MAX_PLAYER_CACHE_SIZE);
        stats.put("detectedTradeCacheSize", detectedTradeCache.size());
        stats.put("detectedTradeCacheMax", detectedTradeCache.getMaxSize());
        stats.put("customPricesSize", customPrices.size());
        stats.put("customPricesMax", MAX_CUSTOM_PRICES_SIZE);

        Map<String, Object> adaptiveStats = detectedTradeCache.getStatistics();
        stats.put("detectedTradeCacheHitRate", adaptiveStats.get("hitRate"));
        stats.put("detectedTradeCacheMissRate", adaptiveStats.get("missRate"));
        stats.put("detectedTradeCacheEvictionRate", adaptiveStats.get("evictionRate"));
        stats.put("detectedTradeCacheAvgHitTime", adaptiveStats.get("averageHitTime"));
        stats.put("detectedTradeCacheAvgMissTime", adaptiveStats.get("averageMissTime"));
        stats.put("detectedTradeCacheSizeAdjustments", adaptiveStats.get("sizeAdjustments"));
        stats.put("detectedTradeCacheMemoryUsage", adaptiveStats.get("estimatedMemoryUsage"));

        return stats;
    }

    private void logVillagerTradeException(String context, VillagerTradeException e, Level level) {
        StringBuilder message = new StringBuilder(context);
        message.append(" - ").append(e.getMessage());

        if (e.getComponent() != null) {
            message.append(" [Component: ").append(e.getComponent()).append("]");
        }
        if (e.getOperation() != null) {
            message.append(" [Operation: ").append(e.getOperation()).append("]");
        }
        if (e.isRecoverable()) {
            message.append(" [Recoverable: true]");
        }

        plugin.getLogger().log(level, message.toString());

        if (e.getCause() != null && plugin.getConfig().getBoolean("logging.debug_database", false)) {
            plugin.getLogger().log(level,
                    "Caused by: " + e.getCause().getClass().getSimpleName() + ": " + e.getCause().getMessage());
        }
    }

    private void executeWithRetry(Runnable operation, String operationName, int maxRetries) {
        int attempts = 0;
        while (attempts < maxRetries) {
            try {
                operation.run();
                return;
            } catch (Exception e) {
                attempts++;
                plugin.getLogger()
                        .severe("Attempt " + attempts + " failed for " + operationName + ": " + e.getMessage());
                if (attempts >= maxRetries) {
                    plugin.getLogger().severe("All retry attempts exhausted for " + operationName);
                    return;
                }
            }
        }
    }

    public boolean isTradeManagementEnabled() {
        return tradeManagementEnabled;
    }

    public void setTradeManagementEnabled(boolean enabled) {
        this.tradeManagementEnabled = enabled;
        persistState();
    }

    public boolean hasHeroOfTheVillageEffect() {
        return hasHeroOfTheVillageEffect;
    }

    public boolean hasRaidEvents() {
        return hasRaidEvents;
    }

    public Map<String, Integer> getCustomPrices() {
        return customPrices;
    }

    /**
     * Sets a custom price for a trade.
     * 
     * @param tradeKey The trade identifier
     * @param price    The custom price
     */
    public void setCustomPrice(String tradeKey, int price) {
        customPrices.put(tradeKey, price);
    }

    /**
     * Removes a custom price for a trade.
     * 
     * @param tradeKey The trade identifier
     */
    public void removeCustomPrice(String tradeKey) {
        customPrices.remove(tradeKey);
    }

    /**
     * Calculates the base price from a merchant recipe (number of emeralds
     * required).
     */
    private int calculateBasePrice(MerchantRecipe recipe) {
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
     * Finds the nearest player to a villager for reputation-based pricing.
     */
    private Player findNearestPlayer(Villager villager) {
        org.bukkit.Location villagerLocation = villager.getLocation();
        Player nearestPlayer = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getWorld().equals(villager.getWorld())) {
                double distance = player.getLocation().distance(villagerLocation);
                if (distance < nearestDistance && distance <= 32) { // Within trading range
                    nearestDistance = distance;
                    nearestPlayer = player;
                }
            }
        }

        return nearestPlayer;
    }
}
