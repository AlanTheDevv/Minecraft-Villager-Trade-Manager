package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;


public class DynamicTradeDetector {

    private final TradeRegistry tradeRegistry;
    private final SimpleTradeMapper simpleTradeMapper;
    private final PerformanceMonitorService performanceMonitor;
    private final Logger logger;

    
    private final Map<String, String> hashCache = new ConcurrentHashMap<>();
    private static final int MAX_CACHE_SIZE = 10000;

    
    private final Map<String, DetectedTrade> tradeCache = new ConcurrentHashMap<>();
    private final Map<String, Long> cacheTimestamps = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 300000L; 

    public DynamicTradeDetector(TradeRegistry tradeRegistry, SimpleTradeMapper simpleTradeMapper, PerformanceMonitorService performanceMonitor, Logger logger) {
        this.tradeRegistry = tradeRegistry;
        this.simpleTradeMapper = simpleTradeMapper;
        this.performanceMonitor = performanceMonitor;
        this.logger = logger;
    }

    
    private void cleanupExpiredCache() {
        long currentTime = System.currentTimeMillis();
        cacheTimestamps.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > CACHE_TTL_MS);

        
        tradeCache.keySet().removeIf(tradeId -> !cacheTimestamps.containsKey(tradeId));

        
        if (hashCache.size() > MAX_CACHE_SIZE) {
            
            int toRemove = hashCache.size() / 5;
            hashCache.keySet().stream()
                .limit(toRemove)
                .forEach(hashCache::remove);
        }
    }

    
    public List<DetectedTrade> scanVillagerTrades(Villager villager) {
        List<DetectedTrade> detectedTrades = new ArrayList<>();

        try {
            
            List<MerchantRecipe> recipes = villager.getRecipes();

            for (MerchantRecipe recipe : recipes) {
                DetectedTrade detectedTrade = analyzeTrade(recipe, villager);
                if (detectedTrade != null) {
                    detectedTrades.add(detectedTrade);
                }
            }
        } catch (Exception e) {
            
            if (logger != null) {
                logger.warning("Error scanning villager trades: " + e.getMessage());
            }
        }

        return detectedTrades;
    }

    
    public DetectedTrade detectTrade(Villager villager, MerchantRecipe recipe) {
        return analyzeTrade(recipe, villager);
    }

    
    private DetectedTrade analyzeTrade(MerchantRecipe recipe, Villager villager) {
        try {
            List<ItemStack> ingredients = recipe.getIngredients();
            ItemStack result = recipe.getResult();

            if (ingredients.isEmpty() || result == null) {
                return null; 
            }

            
            if (villager.getProfession() == null) {
                
                return null;
            }

            
            String professionKey = null;
            try {
                if (villager.getProfession().getKey() != null) {
                    professionKey = villager.getProfession().getKey().getKey().toLowerCase();
                }
            } catch (Exception e) {
                
                if (logger != null) {
                    logger.warning("Failed to get profession key: " + e.getMessage());
                }
                return null;
            }

            if (professionKey == null) {
                return null; 
            }

            String tradeId = generateTradeId(professionKey,
                                           villager.getVillagerLevel(),
                                           ingredients, result);

            
            String knownTradeId = tradeRegistry.identifyTrade(professionKey,
                                                            result, ingredients);

            boolean isKnown = knownTradeId != null;

            
            String simpleName = generateSimpleName(professionKey, result, ingredients, tradeId);

            return new DetectedTrade(
                tradeId,
                professionKey,
                villager.getVillagerLevel(),
                ingredients,
                result,
                recipe.getUses(),
                recipe.getMaxUses(),
                isKnown,
                knownTradeId,
                simpleName
            );

        } catch (Exception e) {
            
            if (logger != null) {
                logger.warning("Error analyzing trade: " + e.getMessage());
            }
            return null;
        }
    }

    
    private String generateTradeId(String profession, int level, List<ItemStack> ingredients, ItemStack result) {
        StringBuilder content = new StringBuilder();

        
        content.append(profession).append("_").append(level).append("_");

        
        List<String> ingredientStrings = ingredients.stream()
            .map(this::itemToString)
            .sorted()
            .collect(Collectors.toList());
        content.append(String.join(",", ingredientStrings)).append("_");

        
        content.append(itemToString(result));

        
        String hash = generateHash(content.toString());

        return profession + "_l" + level + "_" + hash.substring(0, 8);
    }

    
    private String itemToString(ItemStack item) {
        if (item == null) return "null";

        StringBuilder sb = new StringBuilder();
        sb.append(item.getType().name().toLowerCase());
        sb.append(":").append(item.getAmount());

        
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();

            
            if (item.getType() == Material.ENCHANTED_BOOK && meta instanceof EnchantmentStorageMeta) {
                EnchantmentStorageMeta esm = (EnchantmentStorageMeta) meta;
                esm.getStoredEnchants().forEach((ench, level) ->
                    sb.append("_").append(ench.getKey().getKey()).append(":").append(level));
            }
            
            else if (meta.hasEnchants()) {
                meta.getEnchants().forEach((ench, level) ->
                    sb.append("_").append(ench.getKey().getKey()).append(":").append(level));
            }
        }

        return sb.toString();
    }

    
    private String generateHash(String content) {
        
        String cachedHash = hashCache.get(content);
        if (cachedHash != null) {
            
            if (performanceMonitor != null) {
                performanceMonitor.recordHashComputation(true);
            }
            return cachedHash;
        }

        
        if (performanceMonitor != null) {
            performanceMonitor.recordHashComputation(false);
        }

        
        String hash;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(content.getBytes());
            StringBuilder hexString = new StringBuilder();

            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }

            hash = hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            
            hash = String.valueOf(content.hashCode());
        }

        
        if (hashCache.size() < MAX_CACHE_SIZE) {
            hashCache.put(content, hash);
        }

        return hash;
    }

    
    private String generateSimpleName(String profession, ItemStack result, List<ItemStack> ingredients, String tradeId) {
        
        String existingName = simpleTradeMapper.getSimpleName(profession, tradeId);
        if (existingName != null) {
            return existingName;
        }

        
        String baseName = result.getType().name().toLowerCase().replace("_", "");

        
        if (result.hasItemMeta()) {
            ItemMeta meta = result.getItemMeta();

            if (result.getType() == Material.ENCHANTED_BOOK && meta instanceof EnchantmentStorageMeta) {
                EnchantmentStorageMeta esm = (EnchantmentStorageMeta) meta;
                if (esm.hasStoredEnchants()) {
                    Map.Entry<Enchantment, Integer> firstEnchant = esm.getStoredEnchants().entrySet().iterator().next();
                    baseName = firstEnchant.getKey().getKey().getKey().toLowerCase() + "_" + firstEnchant.getValue();
                }
            } else if (meta.hasEnchants()) {
                Map.Entry<Enchantment, Integer> firstEnchant = meta.getEnchants().entrySet().iterator().next();
                baseName = baseName + "_" + firstEnchant.getKey().getKey().getKey().toLowerCase() + "_" + firstEnchant.getValue();
            }
        }

        
        if (simpleTradeMapper.hasSimpleName(profession, baseName)) {
            baseName = baseName + "_" + tradeId.substring(tradeId.length() - 4);
        }

        return baseName;
    }

    
    public static class DetectedTrade {
        private final String tradeId;
        private final String profession;
        private final int level;
        private final List<ItemStack> ingredients;
        private final ItemStack result;
        private final int uses;
        private final int maxUses;
        private final boolean isKnown;
        private final String knownTradeId;
        private final String simpleName;

        public DetectedTrade(String tradeId, String profession, int level, List<ItemStack> ingredients,
                           ItemStack result, int uses, int maxUses, boolean isKnown,
                           String knownTradeId, String simpleName) {
            this.tradeId = tradeId;
            this.profession = profession;
            this.level = level;
            this.ingredients = new ArrayList<>(ingredients);
            this.result = result.clone();
            this.uses = uses;
            this.maxUses = maxUses;
            this.isKnown = isKnown;
            this.knownTradeId = knownTradeId;
            this.simpleName = simpleName;
        }

        
        public String getTradeId() { return tradeId; }
        public String getProfession() { return profession; }
        public int getLevel() { return level; }
        public List<ItemStack> getIngredients() { return new ArrayList<>(ingredients); }
        public ItemStack getResult() { return result.clone(); }
        public int getUses() { return uses; }
        public int getMaxUses() { return maxUses; }
        public boolean isKnown() { return isKnown; }
        public String getKnownTradeId() { return knownTradeId; }
        public String getSimpleName() { return simpleName; }

        @Override
        public String toString() {
            return String.format("DetectedTrade{id=%s, profession=%s, level=%d, result=%s, known=%s, simpleName=%s}",
                               tradeId, profession, level, result.getType().name(), isKnown, simpleName);
        }
    }
}

