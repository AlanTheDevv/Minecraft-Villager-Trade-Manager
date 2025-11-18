package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.cache.AdaptiveCache;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Advanced Trade Enhancement Service providing sophisticated trade mechanics including:
 * - Trade prerequisites and unlock conditions
 * - Randomization algorithms for dynamic trade availability
 * - Discovery mechanics with progressive reveals
 * - Trade chains and sequential unlocks
 * - World-based variations and biome-specific trades
 * - Progressive trade unlocking systems
 *
 * This service extends the basic trade functionality with advanced features
 * that create deeper, more engaging trading experiences.
 *
 * @author Kilo Code
 * @version 1.0.0
 * @since 11.6.0
 */
public class TradeEnhancementService {

    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;
    private final SettingsService settingsService;
    private final ReputationService reputationService;
    private final TradeService tradeService;

    // Core enhancement settings
    private boolean enhancementsEnabled = true;
    private boolean prerequisitesEnabled = true;
    private boolean randomizationEnabled = true;
    private boolean discoveryEnabled = true;
    private boolean tradeChainsEnabled = true;
    private boolean worldVariationsEnabled = true;
    private boolean progressiveUnlockingEnabled = true;

    // Randomization settings
    private double tradeAvailabilityRandomness = 0.15; // 15% chance of random unavailability
    private double priceRandomnessFactor = 0.20; // ±20% price variation
    private int maxRandomTradesPerVillager = 2;

    // Discovery settings
    private int discoveryHintsPerTrade = 3;
    private double discoveryRevealChance = 0.25; // 25% chance to reveal hint on trade
    private long hintCooldownMinutes = 30;

    // Trade chain settings
    private int maxChainDepth = 5;
    private boolean allowCircularChains = false;

    // World variation settings
    private Map<String, Double> biomeTradeModifiers = new ConcurrentHashMap<>();
    private Map<String, Double> dimensionTradeModifiers = new ConcurrentHashMap<>();

    // Caches for performance
    private final AdaptiveCache<String, TradePrerequisite> prerequisiteCache = new AdaptiveCache<>(200, 500, 80.0, 1800000, 0.15); // 30 min TTL
    private final AdaptiveCache<String, TradeChain> tradeChainCache = new AdaptiveCache<>(100, 300, 85.0, 3600000, 0.10); // 1 hour TTL
    private final AdaptiveCache<String, List<String>> playerDiscoveryCache = new AdaptiveCache<>(150, 400, 75.0, 7200000, 0.12); // 2 hour TTL

    // Database table names
    private static final String TABLE_TRADE_PREREQUISITES = "trade_prerequisites";
    private static final String TABLE_TRADE_CHAINS = "trade_chains";
    private static final String TABLE_PLAYER_DISCOVERIES = "player_trade_discoveries";
    private static final String TABLE_WORLD_VARIATIONS = "world_trade_variations";
    private static final String TABLE_UNLOCK_PROGRESS = "trade_unlock_progress";

    /**
     * Creates a new TradeEnhancementService with the specified dependencies.
     *
     * @param plugin The main plugin instance
     * @param databaseService Database service for persistence
     * @param settingsService Settings service for configuration
     * @param reputationService Reputation service for player-based mechanics
     * @param tradeService The base trade service to enhance
     */
    public TradeEnhancementService(VillagerTradeManager plugin, DatabaseService databaseService,
                                 SettingsService settingsService, ReputationService reputationService,
                                 TradeService tradeService) {
        this.plugin = plugin;
        this.databaseService = databaseService;
        this.settingsService = settingsService;
        this.reputationService = reputationService;
        this.tradeService = tradeService;

        initializeConfiguration();
        initializeDatabaseSchema();
        loadConfiguration();
        initializeDefaultVariations();
    }

    /**
     * Initializes the database schema for enhancement features.
     */
    private void initializeDatabaseSchema() {
        try {
            // Trade prerequisites table
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + TABLE_TRADE_PREREQUISITES + " (" +
                "prerequisite_id TEXT PRIMARY KEY, " +
                "trade_id TEXT NOT NULL, " +
                "prerequisite_type TEXT NOT NULL, " +
                "required_value TEXT, " +
                "description TEXT, " +
                "created_at INTEGER NOT NULL" +
                ")",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_prereq_trade ON " + TABLE_TRADE_PREREQUISITES + " (trade_id)",
                null, "initializeDatabaseSchema");

            // Trade chains table
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + TABLE_TRADE_CHAINS + " (" +
                "chain_id TEXT PRIMARY KEY, " +
                "parent_trade_id TEXT NOT NULL, " +
                "child_trade_id TEXT NOT NULL, " +
                "unlock_order INTEGER NOT NULL, " +
                "required_completions INTEGER DEFAULT 1, " +
                "created_at INTEGER NOT NULL" +
                ")",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_chain_unique ON " + TABLE_TRADE_CHAINS + " (parent_trade_id, child_trade_id)",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_chain_parent ON " + TABLE_TRADE_CHAINS + " (parent_trade_id)",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_chain_child ON " + TABLE_TRADE_CHAINS + " (child_trade_id)",
                null, "initializeDatabaseSchema");

            // Player discoveries table
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + TABLE_PLAYER_DISCOVERIES + " (" +
                "player_uuid TEXT NOT NULL, " +
                "trade_id TEXT NOT NULL, " +
                "discovery_level INTEGER DEFAULT 0, " +
                "hints_received INTEGER DEFAULT 0, " +
                "last_hint_time INTEGER, " +
                "fully_discovered BOOLEAN DEFAULT FALSE, " +
                "discovered_at INTEGER, " +
                "PRIMARY KEY (player_uuid, trade_id)" +
                ")",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_discovery_player ON " + TABLE_PLAYER_DISCOVERIES + " (player_uuid)",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_discovery_trade ON " + TABLE_PLAYER_DISCOVERIES + " (trade_id)",
                null, "initializeDatabaseSchema");

            // World variations table
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + TABLE_WORLD_VARIATIONS + " (" +
                "variation_id TEXT PRIMARY KEY, " +
                "world_name TEXT, " +
                "biome_name TEXT, " +
                "dimension_type TEXT, " +
                "trade_modifier REAL DEFAULT 1.0, " +
                "availability_modifier REAL DEFAULT 1.0, " +
                "special_trades TEXT, " +
                "created_at INTEGER NOT NULL" +
                ")",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_variation_world ON " + TABLE_WORLD_VARIATIONS + " (world_name)",
                null, "initializeDatabaseSchema");

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_variation_biome ON " + TABLE_WORLD_VARIATIONS + " (biome_name)",
                null, "initializeDatabaseSchema");

            // Unlock progress table
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + TABLE_UNLOCK_PROGRESS + " (" +
                "player_uuid TEXT NOT NULL, " +
                "trade_id TEXT NOT NULL, " +
                "progress_type TEXT NOT NULL, " +
                "progress_value INTEGER DEFAULT 0, " +
                "last_updated INTEGER NOT NULL, " +
                "PRIMARY KEY (player_uuid, trade_id, progress_type)" +
                ")",
                null, "initializeDatabaseSchema");

        } catch (DatabaseException e) {
            plugin.getLogger().severe("Failed to initialize trade enhancement database schema: " + e.getMessage());
        }
    }

    /**
     * Initializes default configuration values.
     */
    private void initializeConfiguration() {
        // Load from config or set defaults
        this.enhancementsEnabled = plugin.getConfig().getBoolean("trade_enhancements.enabled", true);
        this.prerequisitesEnabled = plugin.getConfig().getBoolean("trade_enhancements.prerequisites.enabled", true);
        this.randomizationEnabled = plugin.getConfig().getBoolean("trade_enhancements.randomization.enabled", true);
        this.discoveryEnabled = plugin.getConfig().getBoolean("trade_enhancements.discovery.enabled", true);
        this.tradeChainsEnabled = plugin.getConfig().getBoolean("trade_enhancements.chains.enabled", true);
        this.worldVariationsEnabled = plugin.getConfig().getBoolean("trade_enhancements.world_variations.enabled", true);
        this.progressiveUnlockingEnabled = plugin.getConfig().getBoolean("trade_enhancements.progressive_unlocking.enabled", true);

        // Randomization settings
        this.tradeAvailabilityRandomness = plugin.getConfig().getDouble("trade_enhancements.randomization.availability_factor", 0.15);
        this.priceRandomnessFactor = plugin.getConfig().getDouble("trade_enhancements.randomization.price_factor", 0.20);
        this.maxRandomTradesPerVillager = plugin.getConfig().getInt("trade_enhancements.randomization.max_random_trades", 2);

        // Discovery settings
        this.discoveryHintsPerTrade = plugin.getConfig().getInt("trade_enhancements.discovery.hints_per_trade", 3);
        this.discoveryRevealChance = plugin.getConfig().getDouble("trade_enhancements.discovery.reveal_chance", 0.25);
        this.hintCooldownMinutes = plugin.getConfig().getLong("trade_enhancements.discovery.hint_cooldown_minutes", 30);

        // Chain settings
        this.maxChainDepth = plugin.getConfig().getInt("trade_enhancements.chains.max_depth", 5);
        this.allowCircularChains = plugin.getConfig().getBoolean("trade_enhancements.chains.allow_circular", false);
    }

    /**
     * Loads configuration from database.
     */
    private void loadConfiguration() {
        try {
            // Load world variations
            databaseService.executeQuery(
                "SELECT * FROM " + TABLE_WORLD_VARIATIONS,
                rs -> {
                    while (rs.next()) {
                        String worldName = rs.getString("world_name");
                        String biomeName = rs.getString("biome_name");
                        String dimensionType = rs.getString("dimension_type");
                        double tradeModifier = rs.getDouble("trade_modifier");

                        if (worldName != null) {
                            dimensionTradeModifiers.put(worldName, tradeModifier);
                        }
                        if (biomeName != null) {
                            biomeTradeModifiers.put(biomeName, tradeModifier);
                        }
                        if (dimensionType != null) {
                            dimensionTradeModifiers.put("dimension_" + dimensionType, tradeModifier);
                        }
                    }
                    return null;
                }, "loadConfiguration");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to load trade enhancement configuration: " + e.getMessage());
        }
    }

    /**
     * Initializes default world variations.
     */
    private void initializeDefaultVariations() {
        // Default biome modifiers
        biomeTradeModifiers.put("DESERT", 1.2); // Desert trades are more expensive
        biomeTradeModifiers.put("SAVANNA", 0.9); // Savanna trades are cheaper
        biomeTradeModifiers.put("TAIGA", 1.1); // Taiga trades slightly more expensive
        biomeTradeModifiers.put("SNOWY_TUNDRA", 1.3); // Cold biomes more expensive
        biomeTradeModifiers.put("MUSHROOM_FIELDS", 0.7); // Mushroom biomes cheaper

        // Default dimension modifiers
        dimensionTradeModifiers.put("NORMAL", 1.0);
        dimensionTradeModifiers.put("NETHER", 1.5); // Nether trades more expensive
        dimensionTradeModifiers.put("THE_END", 2.0); // End trades very expensive

        // Save defaults to database
        saveDefaultVariations();
    }

    /**
     * Saves default variations to database.
     */
    private void saveDefaultVariations() {
        long currentTime = System.currentTimeMillis();

        biomeTradeModifiers.forEach((biome, modifier) -> {
            try {
                databaseService.executeUpdate(
                    "INSERT OR REPLACE INTO " + TABLE_WORLD_VARIATIONS +
                    " (variation_id, world_name, biome_name, dimension_type, trade_modifier, availability_modifier, special_trades, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    pstmt -> {
                        pstmt.setString(1, "biome_" + biome.toLowerCase());
                        pstmt.setString(2, null);
                        pstmt.setString(3, biome);
                        pstmt.setString(4, null);
                        pstmt.setDouble(5, modifier);
                        pstmt.setDouble(6, 1.0);
                        pstmt.setString(7, null);
                        pstmt.setLong(8, currentTime);
                    }, "saveDefaultVariations");
            } catch (DatabaseException e) {
                plugin.getLogger().warning("Failed to save biome variation: " + biome);
            }
        });

        dimensionTradeModifiers.forEach((dimension, modifier) -> {
            try {
                databaseService.executeUpdate(
                    "INSERT OR REPLACE INTO " + TABLE_WORLD_VARIATIONS +
                    " (variation_id, world_name, biome_name, dimension_type, trade_modifier, availability_modifier, special_trades, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    pstmt -> {
                        pstmt.setString(1, "dimension_" + dimension.toLowerCase());
                        pstmt.setString(2, null);
                        pstmt.setString(3, null);
                        pstmt.setString(4, dimension);
                        pstmt.setDouble(5, modifier);
                        pstmt.setDouble(6, 1.0);
                        pstmt.setString(7, null);
                        pstmt.setLong(8, currentTime);
                    }, "saveDefaultVariations");
            } catch (DatabaseException e) {
                plugin.getLogger().warning("Failed to save dimension variation: " + dimension);
            }
        });
    }

    // Core enhancement methods will be implemented in subsequent steps

    /**
     * Checks if trade enhancements are enabled.
     * @return true if enhancements are enabled
     */
    public boolean isEnhancementsEnabled() {
        return enhancementsEnabled;
    }

    /**
     * Enables or disables trade enhancements.
     * @param enabled whether to enable enhancements
     */
    public void setEnhancementsEnabled(boolean enabled) {
        this.enhancementsEnabled = enabled;
        settingsService.saveSettingToDatabase("trade_enhancements_enabled", String.valueOf(enabled));
    }

    /**
     * Gets the current cache statistics for monitoring.
     * @return map of cache statistics
     */
    public Map<String, Object> getCacheStatistics() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("prerequisiteCacheSize", prerequisiteCache.size());
        stats.put("prerequisiteCacheMax", prerequisiteCache.getMaxSize());
        stats.put("tradeChainCacheSize", tradeChainCache.size());
        stats.put("tradeChainCacheMax", tradeChainCache.getMaxSize());
        stats.put("playerDiscoveryCacheSize", playerDiscoveryCache.size());
        stats.put("playerDiscoveryCacheMax", playerDiscoveryCache.getMaxSize());

        // Add cache hit rates
        Map<String, Object> prereqStats = prerequisiteCache.getStatistics();
        Map<String, Object> chainStats = tradeChainCache.getStatistics();
        Map<String, Object> discoveryStats = playerDiscoveryCache.getStatistics();

        stats.put("prerequisiteCacheHitRate", prereqStats.get("hitRate"));
        stats.put("tradeChainCacheHitRate", chainStats.get("hitRate"));
        stats.put("playerDiscoveryCacheHitRate", discoveryStats.get("hitRate"));

        return stats;
    }

    /**
     * Shuts down the enhancement service and cleans up resources.
     */
    public void shutdown() {
        prerequisiteCache.clear();
        tradeChainCache.clear();
        playerDiscoveryCache.clear();

        biomeTradeModifiers.clear();
        dimensionTradeModifiers.clear();

        plugin.getLogger().info("TradeEnhancementService caches cleared during shutdown");
    }

    // ===== PREREQUISITE MANAGEMENT =====

    /**
     * Adds a prerequisite for a trade.
     */
    public void addTradePrerequisite(String tradeId, PrerequisiteType type, String requiredValue, String description) {
        if (!prerequisitesEnabled) return;

        String prerequisiteId = generatePrerequisiteId(tradeId, type);
        TradePrerequisite prerequisite = new TradePrerequisite(prerequisiteId, tradeId, type, requiredValue, description);

        try {
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO " + TABLE_TRADE_PREREQUISITES +
                " (prerequisite_id, trade_id, prerequisite_type, required_value, description, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, prerequisiteId);
                    pstmt.setString(2, tradeId);
                    pstmt.setString(3, type.name());
                    pstmt.setString(4, requiredValue);
                    pstmt.setString(5, description);
                    pstmt.setLong(6, prerequisite.getCreatedAt());
                }, "addTradePrerequisite");

            prerequisiteCache.put(prerequisiteId, prerequisite);

            if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                plugin.getLogger().fine("Added prerequisite " + prerequisiteId + " for trade: " + tradeId);
            }
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to add trade prerequisite: " + e.getMessage());
        }
    }

    /**
     * Removes a prerequisite for a trade.
     */
    public void removeTradePrerequisite(String prerequisiteId) {
        prerequisiteCache.remove(prerequisiteId);

        try {
            databaseService.executeUpdate(
                "DELETE FROM " + TABLE_TRADE_PREREQUISITES + " WHERE prerequisite_id = ?",
                pstmt -> pstmt.setString(1, prerequisiteId),
                "removeTradePrerequisite");
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to remove trade prerequisite: " + e.getMessage());
        }
    }

    /**
     * Gets all prerequisites for a specific trade.
     */
    public List<TradePrerequisite> getTradePrerequisites(String tradeId) {
        List<TradePrerequisite> prerequisites = new ArrayList<>();

        try {
            databaseService.executeQuery(
                "SELECT * FROM " + TABLE_TRADE_PREREQUISITES + " WHERE trade_id = ?",
                rs -> {
                    while (rs.next()) {
                        String prerequisiteId = rs.getString("prerequisite_id");
                        String typeStr = rs.getString("prerequisite_type");
                        String requiredValue = rs.getString("required_value");
                        String description = rs.getString("description");

                        try {
                            PrerequisiteType type = PrerequisiteType.valueOf(typeStr);
                            TradePrerequisite prereq = new TradePrerequisite(prerequisiteId, tradeId, type, requiredValue, description);
                            prerequisites.add(prereq);
                            prerequisiteCache.put(prerequisiteId, prereq);
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid prerequisite type: " + typeStr);
                        }
                    }
                    return null;
                }, tradeId);
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to load trade prerequisites: " + e.getMessage());
        }

        return prerequisites;
    }

    /**
     * Checks if all prerequisites are met for a trade.
     */
    public boolean arePrerequisitesMet(String tradeId, Player player, Villager villager, Map<String, Object> context) {
        if (!prerequisitesEnabled) return true;

        List<TradePrerequisite> prerequisites = getTradePrerequisites(tradeId);
        if (prerequisites.isEmpty()) return true;

        for (TradePrerequisite prereq : prerequisites) {
            if (!prereq.isMet(player, villager, context, this)) {
                if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                    plugin.getLogger().fine("Prerequisite not met for trade " + tradeId + ": " + prereq.getDescription());
                }
                return false;
            }
        }

        return true;
    }

    /**
     * Gets unmet prerequisites for a trade (for UI display).
     */
    public List<String> getUnmetPrerequisites(String tradeId, Player player, Villager villager, Map<String, Object> context) {
        List<String> unmet = new ArrayList<>();

        if (!prerequisitesEnabled) return unmet;

        List<TradePrerequisite> prerequisites = getTradePrerequisites(tradeId);
        for (TradePrerequisite prereq : prerequisites) {
            if (!prereq.isMet(player, villager, context, this)) {
                unmet.add(prereq.getDescription());
            }
        }

        return unmet;
    }

    private String generatePrerequisiteId(String tradeId, PrerequisiteType type) {
        return tradeId + "_" + type.name().toLowerCase() + "_" + System.currentTimeMillis();
    }

    // ===== RANDOMIZATION ALGORITHMS =====

    /**
     * Applies randomization to trade availability based on configured factors.
     */
    public boolean isTradeRandomlyAvailable(String tradeId, Player player, Villager villager) {
        if (!randomizationEnabled) return true;

        // Base availability check
        double baseChance = 1.0 - tradeAvailabilityRandomness;

        // Apply player-based modifiers
        if (player != null) {
            // Better players get slightly better availability
            int reputation = reputationService != null ? reputationService.getPlayerReputation(player.getUniqueId()) : 0;
            double reputationModifier = Math.min(reputation / 1000.0, 0.1); // Max 10% bonus
            baseChance += reputationModifier;
        }

        // Apply villager-based modifiers
        if (villager != null) {
            // Higher level villagers have better availability
            double levelModifier = villager.getVillagerLevel() * 0.02; // 2% per level
            baseChance += levelModifier;
        }

        // Apply world-based modifiers
        double worldModifier = getWorldAvailabilityModifier(player != null ? player.getLocation().getWorld() : null,
                                                          player != null ? player.getLocation().getBlock().getBiome() : null);
        baseChance *= worldModifier;

        // Generate random result
        double random = ThreadLocalRandom.current().nextDouble();
        boolean available = random < Math.min(baseChance, 1.0);

        if (plugin.getConfig().getBoolean("logging.debug_trades", false) && !available) {
            plugin.getLogger().fine("Trade " + tradeId + " randomly unavailable (chance: " + String.format("%.2f", baseChance) + ")");
        }

        return available;
    }

    /**
     * Applies randomization to trade pricing.
     */
    public int applyPriceRandomization(int basePrice, String tradeId, Player player, Villager villager) {
        if (!randomizationEnabled || basePrice <= 0) return basePrice;

        // Calculate randomization range
        double variance = priceRandomnessFactor;
        double minMultiplier = 1.0 - variance;
        double maxMultiplier = 1.0 + variance;

        // Apply player-based modifiers to reduce randomization for good players
        if (player != null && reputationService != null) {
            int reputation = reputationService.getPlayerReputation(player.getUniqueId());
            double reputationDiscount = Math.min(reputation / 2000.0, 0.2); // Max 20% reduction in randomization
            variance *= (1.0 - reputationDiscount);
            minMultiplier = 1.0 - variance;
            maxMultiplier = 1.0 + variance;
        }

        // Generate random multiplier
        double multiplier = minMultiplier + (ThreadLocalRandom.current().nextDouble() * (maxMultiplier - minMultiplier));

        // Apply world-based modifiers
        double worldModifier = getWorldPriceModifier(player != null ? player.getLocation().getWorld() : null,
                                                   player != null ? player.getLocation().getBlock().getBiome() : null);
        multiplier *= worldModifier;

        int randomizedPrice = (int) Math.max(1, Math.round(basePrice * multiplier));

        if (plugin.getConfig().getBoolean("logging.debug_trades", false) &&
            Math.abs(randomizedPrice - basePrice) > basePrice * 0.1) { // Log significant changes
            plugin.getLogger().fine("Trade " + tradeId + " price randomized: " + basePrice + " -> " + randomizedPrice +
                                  " (multiplier: " + String.format("%.2f", multiplier) + ")");
        }

        return randomizedPrice;
    }

    /**
     * Generates random additional trades for a villager.
     */
    public List<String> generateRandomTrades(String profession, int villagerLevel, Player player) {
        List<String> randomTrades = new ArrayList<>();

        if (!randomizationEnabled || maxRandomTradesPerVillager <= 0) return randomTrades;

        // Get all available trades for this profession and level
        List<String> availableTrades = TradeRegistry.getTradesForProfession(profession);
        if (availableTrades == null || availableTrades.isEmpty()) return randomTrades;

        // Filter trades that are appropriate for this level
        availableTrades = availableTrades.stream()
            .filter(tradeId -> {
                int tradeTier = extractTradeTierFromId(tradeId);
                return tradeTier <= villagerLevel + 1; // Allow trades up to one tier above current level
            })
            .collect(java.util.stream.Collectors.toList());

        if (availableTrades.size() <= 3) return randomTrades; // Not enough trades to randomize

        // Determine how many random trades to add
        int numRandomTrades = Math.min(maxRandomTradesPerVillager,
                                     Math.max(1, availableTrades.size() / 4)); // Max 25% of available trades

        // Randomly select trades
        Collections.shuffle(availableTrades);
        for (int i = 0; i < numRandomTrades && i < availableTrades.size(); i++) {
            if (ThreadLocalRandom.current().nextDouble() < 0.3) { // 30% chance for each potential trade
                randomTrades.add(availableTrades.get(i));
            }
        }

        if (plugin.getConfig().getBoolean("logging.debug_trades", false) && !randomTrades.isEmpty()) {
            plugin.getLogger().fine("Generated " + randomTrades.size() + " random trades for " + profession + " level " + villagerLevel);
        }

        return randomTrades;
    }

    /**
     * Gets world-based availability modifier.
     */
    private double getWorldAvailabilityModifier(World world, Biome biome) {
        double modifier = 1.0;

        if (biome != null) {
            modifier *= biomeTradeModifiers.getOrDefault(biome.name(), 1.0);
        }

        if (world != null) {
            String dimensionKey = getDimensionKey(world);
            modifier *= dimensionTradeModifiers.getOrDefault(dimensionKey, 1.0);
        }

        return modifier;
    }

    /**
     * Gets world-based price modifier.
     */
    private double getWorldPriceModifier(World world, Biome biome) {
        double modifier = 1.0;

        if (biome != null) {
            modifier *= biomeTradeModifiers.getOrDefault(biome.name(), 1.0);
        }

        if (world != null) {
            String dimensionKey = getDimensionKey(world);
            modifier *= dimensionTradeModifiers.getOrDefault(dimensionKey, 1.0);
        }

        return modifier;
    }

    /**
     * Extracts dimension key from world.
     */
    private String getDimensionKey(World world) {
        if (world == null) return "NORMAL";

        String worldName = world.getName().toLowerCase();
        if (worldName.contains("nether")) return "NETHER";
        if (worldName.contains("end") || worldName.contains("the_end")) return "THE_END";

        return "NORMAL";
    }

    /**
     * Simple trade tier extraction from trade ID.
     */
    private int extractTradeTierFromId(String tradeId) {
        if (tradeId == null) return 1;

        if (tradeId.contains("_l5") || tradeId.contains("master")) return 5;
        if (tradeId.contains("_l4") || tradeId.contains("expert")) return 4;
        if (tradeId.contains("_l3") || tradeId.contains("journeyman")) return 3;
        if (tradeId.contains("_l2") || tradeId.contains("apprentice")) return 2;

        return 1; // Novice
    }

    // ===== DISCOVERY MECHANICS =====

    /**
     * Records that a player has discovered a trade.
     */
    public void recordTradeDiscovery(Player player, String tradeId) {
        if (!discoveryEnabled || player == null) return;

        UUID playerId = player.getUniqueId();
        String cacheKey = playerId + "_" + tradeId;

        try {
            // Check if already fully discovered
            boolean isFullyDiscovered = databaseService.executeQuery(
                "SELECT fully_discovered FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = '" + playerId.toString() + "' AND trade_id = '" + tradeId + "'",
                rs -> {
                    if (rs.next()) {
                        return rs.getBoolean("fully_discovered");
                    }
                    return false;
                }, "checkFullyDiscovered");

            if (isFullyDiscovered) return;

            // Update or insert discovery record
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO " + TABLE_PLAYER_DISCOVERIES +
                " (player_uuid, trade_id, discovery_level, hints_received, last_hint_time, fully_discovered, discovered_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, playerId.toString());
                    pstmt.setString(2, tradeId);
                    pstmt.setInt(3, discoveryHintsPerTrade); // Fully discovered
                    pstmt.setInt(4, discoveryHintsPerTrade);
                    pstmt.setLong(5, System.currentTimeMillis());
                    pstmt.setBoolean(6, true);
                    pstmt.setLong(7, System.currentTimeMillis());
                }, "recordTradeDiscovery");

            // Update cache
            List<String> discoveredTrades = playerDiscoveryCache.get(playerId.toString());
            if (discoveredTrades == null) {
                discoveredTrades = new ArrayList<>();
            }
            if (!discoveredTrades.contains(tradeId)) {
                discoveredTrades = new ArrayList<>(discoveredTrades); // Create new list for immutability
                discoveredTrades.add(tradeId);
                playerDiscoveryCache.put(playerId.toString(), discoveredTrades);
            }

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Player " + player.getName() + " fully discovered trade: " + tradeId);
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to record trade discovery: " + e.getMessage());
        }
    }

    /**
     * Attempts to provide a hint about an undiscovered trade.
     */
    public Optional<String> provideTradeHint(Player player, String tradeId) {
        if (!discoveryEnabled || player == null) return Optional.empty();

        UUID playerId = player.getUniqueId();

        try {
            // Check current discovery status
            Map<String, Object> discoveryData = databaseService.executeQuery(
                "SELECT discovery_level, hints_received, last_hint_time FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = '" + playerId.toString() + "' AND trade_id = '" + tradeId + "'",
                rs -> {
                    if (rs.next()) {
                        Map<String, Object> data = new HashMap<>();
                        data.put("discovery_level", rs.getInt("discovery_level"));
                        data.put("hints_received", rs.getInt("hints_received"));
                        data.put("last_hint_time", rs.getLong("last_hint_time"));
                        return data;
                    }
                    return null;
                }, "checkDiscoveryStatus");

            // Check hint cooldown
            if (discoveryData != null) {
                long lastHintTime = (Long) discoveryData.get("last_hint_time");
                long timeSinceLastHint = System.currentTimeMillis() - lastHintTime;
                if (timeSinceLastHint < hintCooldownMinutes * 60 * 1000) {
                    return Optional.empty(); // Cooldown not expired
                }
            }

            // Determine if hint should be given
            if (ThreadLocalRandom.current().nextDouble() < discoveryRevealChance) {
                String hint = generateTradeHint(tradeId, discoveryData);

                // Update hint count
                int newHintsReceived = discoveryData != null ?
                    (Integer) discoveryData.get("hints_received") + 1 : 1;

                databaseService.executeUpdate(
                    "INSERT OR REPLACE INTO " + TABLE_PLAYER_DISCOVERIES +
                    " (player_uuid, trade_id, discovery_level, hints_received, last_hint_time, fully_discovered, discovered_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?)",
                    pstmt -> {
                        pstmt.setString(1, playerId.toString());
                        pstmt.setString(2, tradeId);
                        pstmt.setInt(3, Math.min(newHintsReceived, discoveryHintsPerTrade));
                        pstmt.setInt(4, newHintsReceived);
                        pstmt.setLong(5, System.currentTimeMillis());
                        pstmt.setBoolean(6, newHintsReceived >= discoveryHintsPerTrade);
                        pstmt.setLong(7, discoveryData != null ? (Long) discoveryData.get("discovered_at") : System.currentTimeMillis());
                    }, "provideTradeHint");

                if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                    plugin.getLogger().fine("Provided hint for trade " + tradeId + " to player " + player.getName());
                }

                return Optional.of(hint);
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to provide trade hint: " + e.getMessage());
        }

        return Optional.empty();
    }

    /**
     * Gets all discovered trades for a player.
     */
    public List<String> getDiscoveredTrades(Player player) {
        if (!discoveryEnabled || player == null) return new ArrayList<>();

        UUID playerId = player.getUniqueId();
        String cacheKey = playerId.toString();

        // Check cache first
        List<String> cached = playerDiscoveryCache.get(cacheKey);
        if (cached != null) {
            return new ArrayList<>(cached);
        }

        List<String> discoveredTrades = new ArrayList<>();

        try {
            databaseService.executeQuery(
                "SELECT trade_id FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = ? AND fully_discovered = 1",
                rs -> {
                    while (rs.next()) {
                        discoveredTrades.add(rs.getString("trade_id"));
                    }
                    return null;
                }, playerId.toString());

            // Cache the result
            playerDiscoveryCache.put(cacheKey, new ArrayList<>(discoveredTrades));

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to load discovered trades: " + e.getMessage());
        }

        return discoveredTrades;
    }

    /**
     * Gets discovery progress for a trade (0.0 to 1.0).
     */
    public double getDiscoveryProgress(Player player, String tradeId) {
        if (!discoveryEnabled || player == null) return 0.0;

        try {
            Integer hintsReceived = databaseService.executeQuery(
                "SELECT hints_received FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "' AND trade_id = '" + tradeId + "'",
                rs -> {
                    if (rs.next()) {
                        return rs.getInt("hints_received");
                    }
                    return 0;
                }, "getDiscoveryProgress");

            return Math.min((double) hintsReceived / discoveryHintsPerTrade, 1.0);

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get discovery progress: " + e.getMessage());
            return 0.0;
        }
    }

    /**
     * Generates a contextual hint for a trade.
     */
    private String generateTradeHint(String tradeId, Map<String, Object> discoveryData) {
        int hintLevel = discoveryData != null ? (Integer) discoveryData.get("hints_received") + 1 : 1;

        // Get trade definition for context
        var tradeDefinition = TradeRegistry.getTradeDefinition(tradeId);
        if (tradeDefinition == null) {
            return "§e[Discovery] §fA mysterious trade awaits...";
        }

        switch (hintLevel) {
            case 1:
                return "§e[Discovery] §fYou sense that " + tradeDefinition.getProfession().toLowerCase() +
                       "s might offer something related to " + getItemCategoryHint(tradeDefinition) + "...";

            case 2:
                return "§e[Discovery] §fThe " + tradeDefinition.getProfession().toLowerCase() +
                       " seems to be preparing a trade involving " + getItemTypeHint(tradeDefinition) + "...";

            case 3:
            default:
                return "§e[Discovery] §fYou've almost uncovered the " + tradeDefinition.getProfession().toLowerCase() +
                       "'s " + TradeRegistry.getTradeDescription(tradeId).toLowerCase() + " trade!";
        }
    }

    /**
     * Gets a generic category hint for an item.
     */
    private String getItemCategoryHint(TradeRegistry.TradeDefinition definition) {
        String outputMaterial = definition.getOutputMaterial().name().toLowerCase();

        if (outputMaterial.contains("sword") || outputMaterial.contains("axe") ||
            outputMaterial.contains("pickaxe") || outputMaterial.contains("shovel")) {
            return "tools";
        }
        if (outputMaterial.contains("helmet") || outputMaterial.contains("chestplate") ||
            outputMaterial.contains("leggings") || outputMaterial.contains("boots")) {
            return "armor";
        }
        if (outputMaterial.contains("wool") || outputMaterial.contains("carpet") ||
            outputMaterial.contains("bed") || outputMaterial.contains("banner")) {
            return "decorative items";
        }
        if (outputMaterial.contains("potion") || outputMaterial.contains("book")) {
            return "magical items";
        }

        return "useful items";
    }

    /**
     * Gets a type hint for an item.
     */
    private String getItemTypeHint(TradeRegistry.TradeDefinition definition) {
        Material material = definition.getOutputMaterial();
        String name = material.name().toLowerCase().replace("_", " ");

        // Provide partial information
        if (name.contains("diamond")) return "something shiny";
        if (name.contains("iron")) return "something metallic";
        if (name.contains("gold")) return "something golden";
        if (name.contains("wood") || name.contains("plank")) return "something wooden";
        if (name.contains("stone")) return "something stony";

        return "something special";
    }

    // ===== TRADE CHAINS =====

    /**
     * Creates a trade chain linking parent and child trades.
     */
    public void createTradeChain(String parentTradeId, String childTradeId, int requiredCompletions) {
        if (!tradeChainsEnabled) return;

        String chainId = generateChainId(parentTradeId, childTradeId);
        int unlockOrder = getNextUnlockOrder(parentTradeId);

        TradeChain chain = new TradeChain(chainId, parentTradeId, childTradeId, unlockOrder, requiredCompletions);

        try {
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO " + TABLE_TRADE_CHAINS +
                " (chain_id, parent_trade_id, child_trade_id, unlock_order, required_completions, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, chainId);
                    pstmt.setString(2, parentTradeId);
                    pstmt.setString(3, childTradeId);
                    pstmt.setInt(4, unlockOrder);
                    pstmt.setInt(5, requiredCompletions);
                    pstmt.setLong(6, chain.getCreatedAt());
                }, "createTradeChain");

            tradeChainCache.put(chainId, chain);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Created trade chain: " + parentTradeId + " -> " + childTradeId +
                                      " (order: " + unlockOrder + ", completions: " + requiredCompletions + ")");
            }
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to create trade chain: " + e.getMessage());
        }
    }

    /**
     * Gets all child trades that can be unlocked from a parent trade.
     */
    public List<String> getChainUnlocks(String parentTradeId, Player player) {
        if (!tradeChainsEnabled) return new ArrayList<>();

        List<String> unlockedTrades = new ArrayList<>();

        try {
            // Get all chains where the parent is completed
            List<TradeChain> chains = databaseService.executeQuery(
                "SELECT * FROM " + TABLE_TRADE_CHAINS +
                " WHERE parent_trade_id = '" + parentTradeId + "' ORDER BY unlock_order",
                rs -> {
                    List<TradeChain> result = new ArrayList<>();
                    while (rs.next()) {
                        String chainId = rs.getString("chain_id");
                        String childTradeId = rs.getString("child_trade_id");
                        int unlockOrder = rs.getInt("unlock_order");
                        int requiredCompletions = rs.getInt("required_completions");

                        TradeChain chain = new TradeChain(chainId, parentTradeId, childTradeId, unlockOrder, requiredCompletions);
                        result.add(chain);
                        tradeChainCache.put(chainId, chain);
                    }
                    return result;
                }, "getChainUnlocks");

            // Check which chains are completed
            for (TradeChain chain : chains) {
                if (isChainCompleted(chain, player)) {
                    unlockedTrades.add(chain.getChildTradeId());
                }
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get chain unlocks: " + e.getMessage());
        }

        return unlockedTrades;
    }

    /**
     * Checks if a trade chain is completed for a player.
     */
    public boolean isChainCompleted(TradeChain chain, Player player) {
        if (player == null) return false;

        try {
            // Check if player has completed the required number of parent trades
            Integer completions = databaseService.executeQuery(
                "SELECT COUNT(*) as completions FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "' AND trade_id = '" + chain.getParentTradeId() + "' AND fully_discovered = 1",
                rs -> rs.next() ? rs.getInt("completions") : 0,
                "checkChainCompletion");

            return completions >= chain.getRequiredCompletions();

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to check chain completion: " + e.getMessage());
            return false;
        }
    }

    /**
     * Gets the unlock progress for a trade chain.
     */
    public double getChainProgress(TradeChain chain, Player player) {
        if (player == null) return 0.0;

        try {
            Integer currentCompletions = databaseService.executeQuery(
                "SELECT COUNT(*) as completions FROM " + TABLE_PLAYER_DISCOVERIES +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "' AND trade_id = '" + chain.getParentTradeId() + "' AND fully_discovered = 1",
                rs -> rs.next() ? rs.getInt("completions") : 0,
                "getChainProgress");

            return Math.min((double) currentCompletions / chain.getRequiredCompletions(), 1.0);

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get chain progress: " + e.getMessage());
            return 0.0;
        }
    }

    /**
     * Gets all trade chains for debugging/analysis.
     */
    public List<TradeChain> getAllTradeChains() {
        List<TradeChain> chains = new ArrayList<>();

        try {
            databaseService.executeQuery(
                "SELECT * FROM " + TABLE_TRADE_CHAINS + " ORDER BY parent_trade_id, unlock_order",
                rs -> {
                    while (rs.next()) {
                        String chainId = rs.getString("chain_id");
                        String parentTradeId = rs.getString("parent_trade_id");
                        String childTradeId = rs.getString("child_trade_id");
                        int unlockOrder = rs.getInt("unlock_order");
                        int requiredCompletions = rs.getInt("required_completions");

                        TradeChain chain = new TradeChain(chainId, parentTradeId, childTradeId, unlockOrder, requiredCompletions);
                        chains.add(chain);
                    }
                    return null;
                }, "getAllTradeChains");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get all trade chains: " + e.getMessage());
        }

        return chains;
    }

    /**
     * Removes a trade chain.
     */
    public void removeTradeChain(String chainId) {
        tradeChainCache.remove(chainId);

        try {
            databaseService.executeUpdate(
                "DELETE FROM " + TABLE_TRADE_CHAINS + " WHERE chain_id = ?",
                pstmt -> pstmt.setString(1, chainId),
                "removeTradeChain");
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to remove trade chain: " + e.getMessage());
        }
    }

    private String generateChainId(String parentTradeId, String childTradeId) {
        return parentTradeId + "_to_" + childTradeId + "_" + System.currentTimeMillis();
    }

    private int getNextUnlockOrder(String parentTradeId) {
        try {
            Integer maxOrder = databaseService.executeQuery(
                "SELECT MAX(unlock_order) as max_order FROM " + TABLE_TRADE_CHAINS +
                " WHERE parent_trade_id = '" + parentTradeId + "'",
                rs -> rs.next() ? rs.getInt("max_order") : 0,
                "getNextUnlockOrder");

            return maxOrder + 1;

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get next unlock order: " + e.getMessage());
            return 1;
        }
    }

    // ===== WORLD-BASED VARIATIONS =====

    /**
     * Applies world-based variations to a trade.
     */
    public MerchantRecipe applyWorldVariations(MerchantRecipe originalRecipe, String tradeId, Player player, Villager villager) {
        if (!worldVariationsEnabled || originalRecipe == null) return originalRecipe;

        double priceModifier = 1.0;
        double availabilityModifier = 1.0;
        List<String> specialTrades = new ArrayList<>();

        // Get world and biome information
        World world = player != null ? player.getWorld() : (villager != null ? villager.getWorld() : null);
        Biome biome = player != null ? player.getLocation().getBlock().getBiome() :
                      (villager != null ? villager.getLocation().getBlock().getBiome() : null);

        // Apply biome modifiers
        if (biome != null) {
            priceModifier *= biomeTradeModifiers.getOrDefault(biome.name(), 1.0);
        }

        // Apply dimension modifiers
        if (world != null) {
            String dimensionKey = getDimensionKey(world);
            priceModifier *= dimensionTradeModifiers.getOrDefault(dimensionKey, 1.0);
        }

        // Check for special world-based trades
        if (world != null && biome != null) {
            specialTrades = getSpecialTradesForLocation(world.getName(), biome.name());
        }

        // Apply price modification if significant
        if (Math.abs(priceModifier - 1.0) > 0.05) { // More than 5% difference
            int basePrice = calculateBasePrice(originalRecipe);
            int modifiedPrice = (int) Math.max(1, Math.round(basePrice * priceModifier));

            MerchantRecipe modifiedRecipe = createModifiedRecipe(originalRecipe, modifiedPrice);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Applied world variation to trade " + tradeId +
                                      ": price " + basePrice + " -> " + modifiedPrice +
                                      " (modifier: " + String.format("%.2f", priceModifier) + ")");
            }

            return modifiedRecipe;
        }

        return originalRecipe;
    }

    /**
     * Gets special trades available in a specific location.
     */
    public List<String> getSpecialTradesForLocation(String worldName, String biomeName) {
        List<String> specialTrades = new ArrayList<>();

        try {
            databaseService.executeQuery(
                "SELECT special_trades FROM " + TABLE_WORLD_VARIATIONS +
                " WHERE (world_name = '" + worldName + "' OR world_name IS NULL) " +
                " AND (biome_name = '" + biomeName + "' OR biome_name IS NULL) AND special_trades IS NOT NULL",
                rs -> {
                    while (rs.next()) {
                        String tradesStr = rs.getString("special_trades");
                        if (tradesStr != null && !tradesStr.trim().isEmpty()) {
                            // Parse comma-separated trade IDs
                            String[] trades = tradesStr.split(",");
                            for (String trade : trades) {
                                String trimmed = trade.trim();
                                if (!trimmed.isEmpty() && !specialTrades.contains(trimmed)) {
                                    specialTrades.add(trimmed);
                                }
                            }
                        }
                    }
                    return null;
                }, "getSpecialTradesForLocation");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get special trades for location: " + e.getMessage());
        }

        return specialTrades;
    }

    /**
     * Adds a world variation configuration.
     */
    public void addWorldVariation(String worldName, String biomeName, String dimensionType,
                                 double tradeModifier, double availabilityModifier, List<String> specialTrades) {
        if (!worldVariationsEnabled) return;

        String variationId = generateVariationId(worldName, biomeName, dimensionType);

        try {
            String specialTradesStr = specialTrades != null && !specialTrades.isEmpty() ?
                                     String.join(",", specialTrades) : null;

            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO " + TABLE_WORLD_VARIATIONS +
                " (variation_id, world_name, biome_name, dimension_type, trade_modifier, availability_modifier, special_trades, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, variationId);
                    pstmt.setString(2, worldName);
                    pstmt.setString(3, biomeName);
                    pstmt.setString(4, dimensionType);
                    pstmt.setDouble(5, tradeModifier);
                    pstmt.setDouble(6, availabilityModifier);
                    pstmt.setString(7, specialTradesStr);
                    pstmt.setLong(8, System.currentTimeMillis());
                }, "addWorldVariation");

            // Update in-memory caches
            if (biomeName != null) {
                biomeTradeModifiers.put(biomeName, tradeModifier);
            }
            if (dimensionType != null) {
                dimensionTradeModifiers.put(dimensionType, tradeModifier);
            }

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Added world variation: " + variationId +
                                      " (trade_mod: " + tradeModifier + ", avail_mod: " + availabilityModifier + ")");
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to add world variation: " + e.getMessage());
        }
    }

    /**
     * Gets world variation statistics for monitoring.
     */
    public Map<String, Object> getWorldVariationStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("biomeModifiers", biomeTradeModifiers.size());
        stats.put("dimensionModifiers", dimensionTradeModifiers.size());

        try {
            Integer totalVariations = databaseService.executeQuery(
                "SELECT COUNT(*) as count FROM " + TABLE_WORLD_VARIATIONS,
                rs -> rs.next() ? rs.getInt("count") : 0,
                "getWorldVariationStats");

            stats.put("totalVariations", totalVariations);

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get world variation stats: " + e.getMessage());
            stats.put("totalVariations", 0);
        }

        return stats;
    }

    private String generateVariationId(String worldName, String biomeName, String dimensionType) {
        StringBuilder id = new StringBuilder("variation_");
        if (worldName != null) id.append(worldName).append("_");
        if (biomeName != null) id.append(biomeName).append("_");
        if (dimensionType != null) id.append(dimensionType).append("_");
        id.append(System.currentTimeMillis());
        return id.toString();
    }

    private MerchantRecipe createModifiedRecipe(MerchantRecipe originalRecipe, int newPrice) {
        MerchantRecipe modifiedRecipe = createMerchantRecipe(
            originalRecipe.getResult(),
            getRecipeUses(originalRecipe),
            getRecipeMaxUses(originalRecipe),
            getRecipeHasExperienceReward(originalRecipe),
            getRecipeVillagerExperience(originalRecipe),
            0.0f
        );

        // Modify the price in ingredients
        List<ItemStack> ingredients = new ArrayList<>(originalRecipe.getIngredients());
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack ingredient = ingredients.get(i);
            if (ingredient.getType() == Material.EMERALD) {
                ingredients.set(i, new ItemStack(Material.EMERALD, Math.min(newPrice, 64)));
                break;
            }
        }

        modifiedRecipe.setIngredients(ingredients);

        // Copy other properties
        setRecipeDemand(modifiedRecipe, 0);
        setRecipeSpecialPrice(modifiedRecipe, 0);
        setRecipePriceMultiplier(modifiedRecipe, 0.0f);

        return modifiedRecipe;
    }

    // Helper methods for accessing private methods from TradeService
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
            // Ignore
        }
    }

    private void setRecipeSpecialPrice(MerchantRecipe recipe, int specialPrice) {
        try {
            recipe.setSpecialPrice(specialPrice);
        } catch (NoSuchMethodError e) {
            // Ignore
        }
    }

    private void setRecipePriceMultiplier(MerchantRecipe recipe, float multiplier) {
        try {
            recipe.setPriceMultiplier(multiplier);
        } catch (NoSuchMethodError e) {
            // Ignore
        }
    }

    private MerchantRecipe createMerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward, int villagerExperience, float priceMultiplier) {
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

    // ===== PROGRESSIVE TRADE UNLOCKING =====

    /**
     * Checks if a trade is unlocked for a player based on progressive criteria.
     */
    public boolean isTradeUnlockedForPlayer(String tradeId, Player player, Villager villager) {
        if (!progressiveUnlockingEnabled) return true;
        if (player == null) return true;

        // Check experience-based unlocks
        if (!checkExperienceUnlock(tradeId, player)) {
            return false;
        }

        // Check achievement-based unlocks
        if (!checkAchievementUnlock(tradeId, player)) {
            return false;
        }

        // Check villager relationship unlocks
        if (villager != null && !checkVillagerRelationshipUnlock(tradeId, player, villager)) {
            return false;
        }

        return true;
    }

    /**
     * Records progress toward unlocking a trade.
     */
    public void recordUnlockProgress(String tradeId, Player player, String progressType, int progressAmount) {
        if (!progressiveUnlockingEnabled || player == null) return;

        try {
            // Get current progress
            String progressKey = player.getUniqueId() + "_" + tradeId + "_" + progressType;
            Integer currentProgress = databaseService.executeQuery(
                "SELECT progress_value FROM " + TABLE_UNLOCK_PROGRESS +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "' AND trade_id = '" + tradeId + "' AND progress_type = '" + progressType + "'",
                rs -> rs.next() ? rs.getInt("progress_value") : 0,
                "getCurrentProgress");

            int newProgress = currentProgress + progressAmount;

            // Update or insert progress
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO " + TABLE_UNLOCK_PROGRESS +
                " (player_uuid, trade_id, progress_type, progress_value, last_updated) VALUES (?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, player.getUniqueId().toString());
                    pstmt.setString(2, tradeId);
                    pstmt.setString(3, progressType);
                    pstmt.setInt(4, newProgress);
                    pstmt.setLong(5, System.currentTimeMillis());
                }, "recordUnlockProgress");

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Recorded unlock progress for " + player.getName() +
                                      ": " + tradeId + " (" + progressType + ": " + newProgress + ")");
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to record unlock progress: " + e.getMessage());
        }
    }

    /**
     * Gets the unlock progress for a specific trade and player.
     */
    public Map<String, Integer> getUnlockProgress(String tradeId, Player player) {
        Map<String, Integer> progress = new HashMap<>();

        if (!progressiveUnlockingEnabled || player == null) return progress;

        try {
            databaseService.executeQuery(
                "SELECT progress_type, progress_value FROM " + TABLE_UNLOCK_PROGRESS +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "' AND trade_id = '" + tradeId + "'",
                rs -> {
                    while (rs.next()) {
                        String type = rs.getString("progress_type");
                        int value = rs.getInt("progress_value");
                        progress.put(type, value);
                    }
                    return null;
                }, "getUnlockProgress");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get unlock progress: " + e.getMessage());
        }

        return progress;
    }

    /**
     * Gets all trades that are unlocked for a player.
     */
    public List<String> getUnlockedTradesForPlayer(Player player) {
        List<String> unlockedTrades = new ArrayList<>();

        if (!progressiveUnlockingEnabled || player == null) return unlockedTrades;

        try {
            // Get all trades that have progress records (simplified - in practice you'd check against unlock criteria)
            databaseService.executeQuery(
                "SELECT DISTINCT trade_id FROM " + TABLE_UNLOCK_PROGRESS +
                " WHERE player_uuid = '" + player.getUniqueId().toString() + "'",
                rs -> {
                    while (rs.next()) {
                        unlockedTrades.add(rs.getString("trade_id"));
                    }
                    return null;
                }, "getUnlockedTradesForPlayer");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to get unlocked trades: " + e.getMessage());
        }

        return unlockedTrades;
    }

    /**
     * Sets unlock criteria for a trade.
     */
    public void setUnlockCriteria(String tradeId, String criteriaType, String criteriaValue) {
        if (!progressiveUnlockingEnabled) return;

        try {
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO trade_unlock_criteria (trade_id, criteria_type, criteria_value, created_at) VALUES (?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, tradeId);
                    pstmt.setString(2, criteriaType);
                    pstmt.setString(3, criteriaValue);
                    pstmt.setLong(4, System.currentTimeMillis());
                }, "setUnlockCriteria");

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to set unlock criteria: " + e.getMessage());
        }
    }

    private boolean checkExperienceUnlock(String tradeId, Player player) {
        try {
            // Check if player has enough experience levels
            Integer requiredLevels = databaseService.executeQuery(
                "SELECT criteria_value FROM trade_unlock_criteria WHERE trade_id = '" + tradeId + "' AND criteria_type = 'experience_levels'",
                rs -> rs.next() ? Integer.parseInt(rs.getString("criteria_value")) : null,
                "checkExperienceUnlock");

            if (requiredLevels != null) {
                return player.getLevel() >= requiredLevels;
            }

        } catch (DatabaseException | NumberFormatException e) {
            plugin.getLogger().warning("Failed to check experience unlock: " + e.getMessage());
        }

        return true; // No experience requirement
    }

    private boolean checkAchievementUnlock(String tradeId, Player player) {
        try {
            // Check achievement/statistics requirements
            String requiredAchievement = databaseService.executeQuery(
                "SELECT criteria_value FROM trade_unlock_criteria WHERE trade_id = '" + tradeId + "' AND criteria_type = 'achievement'",
                rs -> rs.next() ? rs.getString("criteria_value") : null,
                "checkAchievementUnlock");

            if (requiredAchievement != null) {
                try {
                    org.bukkit.Statistic statistic = org.bukkit.Statistic.valueOf(requiredAchievement.toUpperCase());
                    return player.getStatistic(statistic) > 0;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            }

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to check achievement unlock: " + e.getMessage());
        }

        return true; // No achievement requirement
    }

    private boolean checkVillagerRelationshipUnlock(String tradeId, Player player, Villager villager) {
        try {
            // Check villager reputation requirement
            Integer requiredReputation = databaseService.executeQuery(
                "SELECT criteria_value FROM trade_unlock_criteria WHERE trade_id = '" + tradeId + "' AND criteria_type = 'villager_reputation'",
                rs -> rs.next() ? Integer.parseInt(rs.getString("criteria_value")) : null,
                "checkVillagerRelationshipUnlock");

            if (requiredReputation != null && reputationService != null) {
                // This would need to be implemented based on villager-specific reputation
                // For now, use general player reputation as proxy
                return reputationService.getPlayerReputation(player.getUniqueId()) >= requiredReputation;
            }

        } catch (DatabaseException | NumberFormatException e) {
            plugin.getLogger().warning("Failed to check villager relationship unlock: " + e.getMessage());
        }

        return true; // No relationship requirement
    }

    // ===== INTEGRATION METHODS =====

    /**
     * Main integration method called by TradeService to apply all enhancements.
     */
    public MerchantRecipe applyAllEnhancements(MerchantRecipe originalRecipe, String tradeId,
                                             Player player, Villager villager, Map<String, Object> context) {
        if (!enhancementsEnabled) return originalRecipe;

        MerchantRecipe enhancedRecipe = originalRecipe;

        // Apply world variations
        if (worldVariationsEnabled) {
            enhancedRecipe = applyWorldVariations(enhancedRecipe, tradeId, player, villager);
        }

        // Apply randomization
        if (randomizationEnabled && enhancedRecipe == originalRecipe) { // Only if not already modified
            int basePrice = calculateBasePrice(originalRecipe);
            int randomizedPrice = applyPriceRandomization(basePrice, tradeId, player, villager);

            if (randomizedPrice != basePrice) {
                enhancedRecipe = createModifiedRecipe(originalRecipe, randomizedPrice);
            }
        }

        return enhancedRecipe;
    }

    /**
     * Checks if a trade should be available based on all enhancement criteria.
     */
    public boolean isTradeAvailable(String tradeId, Player player, Villager villager, Map<String, Object> context) {
        if (!enhancementsEnabled) return true;

        // Check prerequisites
        if (prerequisitesEnabled && !arePrerequisitesMet(tradeId, player, villager, context)) {
            return false;
        }

        // Check progressive unlocking
        if (progressiveUnlockingEnabled && !isTradeUnlockedForPlayer(tradeId, player, villager)) {
            return false;
        }

        // Check randomization
        if (randomizationEnabled && !isTradeRandomlyAvailable(tradeId, player, villager)) {
            return false;
        }

        return true;
    }

    /**
     * Processes trade completion for enhancement systems.
     */
    public void onTradeCompleted(String tradeId, Player player, Villager villager) {
        if (!enhancementsEnabled) return;

        // Record discovery
        if (discoveryEnabled) {
            recordTradeDiscovery(player, tradeId);
        }

        // Record unlock progress
        if (progressiveUnlockingEnabled) {
            recordUnlockProgress(tradeId, player, "trades_completed", 1);
        }

        // Check for chain unlocks
        if (tradeChainsEnabled) {
            List<String> newUnlocks = getChainUnlocks(tradeId, player);
            for (String newTradeId : newUnlocks) {
                if (player != null) {
                    player.sendMessage("§a[Trade Chain] §fYou've unlocked a new trade: " +
                                     TradeRegistry.getTradeDescription(newTradeId));
                }
            }
        }
    }

    // Inner classes for enhancement data structures

    /**
     * Represents a prerequisite that must be met before a trade becomes available.
     */
    public static class TradePrerequisite {
        private final String prerequisiteId;
        private final String tradeId;
        private final PrerequisiteType type;
        private final String requiredValue;
        private final String description;
        private final long createdAt;

        public TradePrerequisite(String prerequisiteId, String tradeId, PrerequisiteType type,
                               String requiredValue, String description) {
            this.prerequisiteId = prerequisiteId;
            this.tradeId = tradeId;
            this.type = type;
            this.requiredValue = requiredValue;
            this.description = description;
            this.createdAt = System.currentTimeMillis();
        }

        /**
         * Checks if this prerequisite is met for the given player and context.
         * This method requires the service instance to access dependencies.
         */
        public boolean isMet(Player player, Villager villager, Map<String, Object> context, TradeEnhancementService service) {
            switch (type) {
                case TIME_BASED:
                    return checkTimeBasedPrerequisite(player);
                case REPUTATION_BASED:
                    return checkReputationBasedPrerequisite(player, service);
                case LEVEL_BASED:
                    return checkLevelBasedPrerequisite(villager);
                case QUEST_BASED:
                    return checkQuestBasedPrerequisite(player, context);
                case WORLD_BASED:
                    return checkWorldBasedPrerequisite(player);
                case ACHIEVEMENT_BASED:
                    return checkAchievementBasedPrerequisite(player);
                default:
                    return true;
            }
        }

        private boolean checkTimeBasedPrerequisite(Player player) {
            try {
                long requiredHours = Long.parseLong(requiredValue);
                long playerPlayTime = player.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE) / (20 * 60 * 60); // Convert ticks to hours
                return playerPlayTime >= requiredHours;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        private boolean checkReputationBasedPrerequisite(Player player, TradeEnhancementService service) {
            if (service.reputationService == null) return true;
            try {
                int requiredReputation = Integer.parseInt(requiredValue);
                return service.reputationService.getPlayerReputation(player.getUniqueId()) >= requiredReputation;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        private boolean checkLevelBasedPrerequisite(Villager villager) {
            try {
                int requiredLevel = Integer.parseInt(requiredValue);
                return villager.getVillagerLevel() >= requiredLevel;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        private boolean checkQuestBasedPrerequisite(Player player, Map<String, Object> context) {
            // Check for completed quests in context or player data
            Object completedQuests = context.get("completed_quests");
            if (completedQuests instanceof Collection) {
                return ((Collection<?>) completedQuests).contains(requiredValue);
            }
            return false;
        }

        private boolean checkWorldBasedPrerequisite(Player player) {
            return player.getWorld().getName().equals(requiredValue);
        }

        private boolean checkAchievementBasedPrerequisite(Player player) {
            try {
                org.bukkit.Statistic statistic = org.bukkit.Statistic.valueOf(requiredValue.toUpperCase());
                return player.getStatistic(statistic) > 0;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        // Getters
        public String getPrerequisiteId() { return prerequisiteId; }
        public String getTradeId() { return tradeId; }
        public PrerequisiteType getType() { return type; }
        public String getRequiredValue() { return requiredValue; }
        public String getDescription() { return description; }
        public long getCreatedAt() { return createdAt; }
    }

    /**
     * Types of prerequisites that can be required for trades.
     */
    public enum PrerequisiteType {
        TIME_BASED("Time-based requirements (play time)"),
        REPUTATION_BASED("Reputation-based requirements"),
        LEVEL_BASED("Villager level requirements"),
        QUEST_BASED("Quest completion requirements"),
        WORLD_BASED("World/dimension requirements"),
        ACHIEVEMENT_BASED("Minecraft achievement/statistics requirements");

        private final String description;

        PrerequisiteType(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    /**
     * Represents a chain of trades where completion of one unlocks another.
     */
    public static class TradeChain {
        private final String chainId;
        private final String parentTradeId;
        private final String childTradeId;
        private final int unlockOrder;
        private final int requiredCompletions;
        private final long createdAt;

        public TradeChain(String chainId, String parentTradeId, String childTradeId,
                         int unlockOrder, int requiredCompletions) {
            this.chainId = chainId;
            this.parentTradeId = parentTradeId;
            this.childTradeId = childTradeId;
            this.unlockOrder = unlockOrder;
            this.requiredCompletions = requiredCompletions;
            this.createdAt = System.currentTimeMillis();
        }

        // Getters
        public String getChainId() { return chainId; }
        public String getParentTradeId() { return parentTradeId; }
        public String getChildTradeId() { return childTradeId; }
        public int getUnlockOrder() { return unlockOrder; }
        public int getRequiredCompletions() { return requiredCompletions; }
        public long getCreatedAt() { return createdAt; }
    }
}