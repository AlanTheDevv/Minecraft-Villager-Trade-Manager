package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Player;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing Wandering Trader mechanics including companion tracking,
 * despawn timers, and special trade management.
 */
public class WanderingTraderService {

    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;
    private final SettingsService settingsService;

    // Cache for wandering trader data
    private final Map<UUID, WanderingTraderData> traderCache = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> traderLlamaCache = new ConcurrentHashMap<>();

    // Special trade registry for wandering traders
    private final Map<String, WanderingTraderTrade> specialTrades = new ConcurrentHashMap<>();

    // Configuration
    private boolean wanderingTraderManagementEnabled = true;
    private int maxLlamasPerTrader = 2;
    private boolean trackLlamaCompanions = true;
    private boolean enableSpecialTrades = true;

    public WanderingTraderService(VillagerTradeManager plugin, DatabaseService databaseService, SettingsService settingsService) {
        this.plugin = plugin;
        this.databaseService = databaseService;
        this.settingsService = settingsService;

        loadConfiguration();
        initializeSpecialTrades();
        initializeDatabaseSchema();
    }

    private void loadConfiguration() {
        this.wanderingTraderManagementEnabled = plugin.getConfig().getBoolean("wandering_traders.enabled", true);
        this.maxLlamasPerTrader = plugin.getConfig().getInt("wandering_traders.max_llamas_per_trader", 2);
        this.trackLlamaCompanions = plugin.getConfig().getBoolean("wandering_traders.track_llama_companions", true);
        this.enableSpecialTrades = plugin.getConfig().getBoolean("wandering_traders.enable_special_trades", true);
    }

    private void initializeSpecialTrades() {
        // Initialize default special trades for wandering traders
        addSpecialTrade(new WanderingTraderTrade(
            "nautilus_shell_trade",
            Arrays.asList(new ItemStack(Material.EMERALD, 5)),
            new ItemStack(Material.NAUTILUS_SHELL, 1),
            3, true, 10, 0.0f, 4
        ));

        addSpecialTrade(new WanderingTraderTrade(
            "blue_ice_trade",
            Arrays.asList(new ItemStack(Material.EMERALD, 6)),
            new ItemStack(Material.BLUE_ICE, 1),
            1, true, 15, 0.0f, 5
        ));

        addSpecialTrade(new WanderingTraderTrade(
            "phantom_membrane_trade",
            Arrays.asList(new ItemStack(Material.EMERALD, 8)),
            new ItemStack(Material.PHANTOM_MEMBRANE, 1),
            2, true, 20, 0.0f, 3
        ));

        addSpecialTrade(new WanderingTraderTrade(
            "dragon_breath_trade",
            Arrays.asList(new ItemStack(Material.EMERALD, 12)),
            new ItemStack(Material.DRAGON_BREATH, 1),
            1, true, 30, 0.0f, 5
        ));

        addSpecialTrade(new WanderingTraderTrade(
            "ancient_debris_trade",
            Arrays.asList(new ItemStack(Material.EMERALD, 15)),
            new ItemStack(Material.ANCIENT_DEBRIS, 1),
            1, true, 50, 0.0f, 5
        ));
    }

    private void initializeDatabaseSchema() {
        try {
            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS wandering_traders (" +
                "trader_uuid TEXT PRIMARY KEY, " +
                "spawn_location_world TEXT NOT NULL, " +
                "spawn_location_x DOUBLE NOT NULL, " +
                "spawn_location_y DOUBLE NOT NULL, " +
                "spawn_location_z DOUBLE NOT NULL, " +
                "spawn_time INTEGER NOT NULL, " +
                "despawn_time INTEGER NOT NULL, " +
                "available_trades TEXT, " +
                "created_at INTEGER NOT NULL DEFAULT 0)",
                null, "createWanderingTradersTable"
            );

            databaseService.executeUpdate(
                "CREATE TABLE IF NOT EXISTS trader_llamas (" +
                "trader_uuid TEXT NOT NULL, " +
                "llama_uuid TEXT NOT NULL, " +
                "created_at INTEGER NOT NULL DEFAULT 0, " +
                "PRIMARY KEY (trader_uuid, llama_uuid))",
                null, "createTraderLlamasTable"
            );

            databaseService.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_wandering_traders_despawn ON wandering_traders(despawn_time)",
                null, "createDespawnIndex"
            );

        } catch (DatabaseException e) {
            plugin.getLogger().severe("Failed to initialize wandering trader database schema: " + e.getMessage());
        }
    }


    /**
     * Data class for storing wandering trader information.
     */
    public static class WanderingTraderData {
        private final UUID traderId;
        private final Location spawnLocation;
        private final long spawnTime;
        private final long despawnTime;
        private final List<String> availableTrades;

        public WanderingTraderData(UUID traderId, Location spawnLocation, long spawnTime, long despawnTime, List<String> availableTrades) {
            this.traderId = traderId;
            this.spawnLocation = spawnLocation;
            this.spawnTime = spawnTime;
            this.despawnTime = despawnTime;
            this.availableTrades = availableTrades != null ? new ArrayList<>(availableTrades) : new ArrayList<>();
        }

        public UUID getTraderId() { return traderId; }
        public Location getSpawnLocation() { return spawnLocation.clone(); }
        public long getSpawnTime() { return spawnTime; }
        public long getDespawnTime() { return despawnTime; }
        public List<String> getAvailableTrades() { return new ArrayList<>(availableTrades); }
        public boolean isExpired() { return System.currentTimeMillis() > despawnTime; }
        public long getTimeUntilDespawn() { return Math.max(0, despawnTime - System.currentTimeMillis()); }
    }

    /**
     * Data class for special wandering trader trades.
     */
    public static class WanderingTraderTrade {
        private final String tradeId;
        private final List<ItemStack> ingredients;
        private final ItemStack result;
        private final int maxUses;
        private final boolean experienceReward;
        private final int villagerExperience;
        private final float priceMultiplier;
        private final int rarity; // 1-5, higher = rarer

        public WanderingTraderTrade(String tradeId, List<ItemStack> ingredients, ItemStack result,
                                  int maxUses, boolean experienceReward, int villagerExperience,
                                  float priceMultiplier, int rarity) {
            this.tradeId = tradeId;
            this.ingredients = new ArrayList<>(ingredients);
            this.result = result.clone();
            this.maxUses = maxUses;
            this.experienceReward = experienceReward;
            this.villagerExperience = villagerExperience;
            this.priceMultiplier = priceMultiplier;
            this.rarity = rarity;
        }

        public String getTradeId() { return tradeId; }
        public List<ItemStack> getIngredients() { return new ArrayList<>(ingredients); }
        public ItemStack getResult() { return result.clone(); }
        public int getMaxUses() { return maxUses; }
        public boolean hasExperienceReward() { return experienceReward; }
        public int getVillagerExperience() { return villagerExperience; }
        public float getPriceMultiplier() { return priceMultiplier; }
        public int getRarity() { return rarity; }

        public MerchantRecipe toMerchantRecipe() {
            MerchantRecipe recipe = new MerchantRecipe(result, 0, maxUses, experienceReward, villagerExperience, priceMultiplier);
            recipe.setIngredients(ingredients);
            return recipe;
        }
    }



    /**
     * Registers a wandering trader when it spawns.
     */
    public void registerWanderingTrader(WanderingTrader trader) {
        if (!wanderingTraderManagementEnabled) return;

        UUID traderId = trader.getUniqueId();
        Location location = trader.getLocation();
        long currentTime = System.currentTimeMillis();

        // Calculate despawn time (40-60 minutes from spawn)
        long despawnTime = currentTime + (40 + new Random().nextInt(21)) * 60 * 1000;

        List<String> availableTrades = generateAvailableTrades(trader);

        WanderingTraderData data = new WanderingTraderData(traderId, location, currentTime, despawnTime, availableTrades);

        // Cache the data
        traderCache.put(traderId, data);

        // Persist to database
        saveTraderData(data);

        // Apply special trades if enabled
        if (enableSpecialTrades) {
            applySpecialTrades(trader, availableTrades);
        }

        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
            plugin.getLogger().fine("Registered wandering trader: " + traderId + " at " + location.toString());
        }
    }

    /**
     * Unregisters a wandering trader (when it despawns or is killed).
     */
    public void unregisterWanderingTrader(UUID traderId) {
        traderCache.remove(traderId);
        traderLlamaCache.remove(traderId);

        // Remove from database
        try {
            databaseService.executeUpdate(
                "DELETE FROM wandering_traders WHERE trader_uuid = ?",
                pstmt -> {
                    pstmt.setString(1, traderId.toString());
                },
                "deleteWanderingTrader"
            );
            databaseService.executeUpdate(
                "DELETE FROM trader_llamas WHERE trader_uuid = ?",
                pstmt -> {
                    pstmt.setString(1, traderId.toString());
                },
                "deleteTraderLlamas"
            );
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to remove wandering trader data: " + e.getMessage());
        }

        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
            plugin.getLogger().fine("Unregistered wandering trader: " + traderId);
        }
    }

    /**
     * Registers a llama as a companion to a wandering trader.
     */
    public void registerLlamaCompanion(WanderingTrader trader, Llama llama) {
        if (!trackLlamaCompanions) return;

        UUID traderId = trader.getUniqueId();
        UUID llamaId = llama.getUniqueId();

        traderLlamaCache.computeIfAbsent(traderId, k -> ConcurrentHashMap.newKeySet()).add(llamaId);

        // Persist to database
        try {
            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO trader_llamas (trader_uuid, llama_uuid, created_at) VALUES (?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, traderId.toString());
                    pstmt.setString(2, llamaId.toString());
                    pstmt.setLong(3, System.currentTimeMillis());
                },
                "insertTraderLlama"
            );
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to save llama companion data: " + e.getMessage());
        }

        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
            plugin.getLogger().fine("Registered llama companion: " + llamaId + " for trader: " + traderId);
        }
    }

    /**
     * Gets all llama companions for a wandering trader.
     */
    public Set<UUID> getLlamaCompanions(UUID traderId) {
        return new HashSet<>(traderLlamaCache.getOrDefault(traderId, Collections.emptySet()));
    }


    /**
     * Gets wandering trader data by UUID.
     */
    public WanderingTraderData getTraderData(UUID traderId) {
        // Check cache first
        WanderingTraderData cached = traderCache.get(traderId);
        if (cached != null && !cached.isExpired()) {
            return cached;
        }

        // Load from database
        return loadTraderData(traderId);
    }

    /**
     * Gets all active wandering traders.
     */
    public Collection<WanderingTraderData> getActiveTraders() {
        long currentTime = System.currentTimeMillis();

        // Clean expired traders from cache
        traderCache.entrySet().removeIf(entry -> entry.getValue().isExpired());

        return new ArrayList<>(traderCache.values());
    }

    /**
     * Finds the nearest wandering trader to a location.
     */
    public WanderingTraderData findNearestTrader(Location location, double maxDistance) {
        WanderingTraderData nearest = null;
        double nearestDistance = maxDistance;

        for (WanderingTraderData data : getActiveTraders()) {
            if (data.getSpawnLocation().getWorld().equals(location.getWorld())) {
                double distance = data.getSpawnLocation().distance(location);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = data;
                }
            }
        }

        return nearest;
    }

    /**
     * Adds a special trade to the registry.
     */
    public void addSpecialTrade(WanderingTraderTrade trade) {
        specialTrades.put(trade.getTradeId(), trade);
    }

    /**
     * Gets a special trade by ID.
     */
    public WanderingTraderTrade getSpecialTrade(String tradeId) {
        return specialTrades.get(tradeId);
    }

    /**
     * Gets all special trades.
     */
    public Collection<WanderingTraderTrade> getAllSpecialTrades() {
        return new ArrayList<>(specialTrades.values());
    }

    /**
     * Gets special trades filtered by rarity.
     */
    public List<WanderingTraderTrade> getSpecialTradesByRarity(int minRarity, int maxRarity) {
        return specialTrades.values().stream()
            .filter(trade -> trade.getRarity() >= minRarity && trade.getRarity() <= maxRarity)
            .collect(ArrayList::new, (list, trade) -> list.add(trade), ArrayList::addAll);
    }

    private List<String> generateAvailableTrades(WanderingTrader trader) {
        List<String> trades = new ArrayList<>();

        if (enableSpecialTrades) {
            // Randomly select 2-4 special trades based on rarity
            List<WanderingTraderTrade> availableTrades = new ArrayList<>(specialTrades.values());
            Collections.shuffle(availableTrades);

            int numTrades = 2 + new Random().nextInt(3); // 2-4 trades
            for (int i = 0; i < Math.min(numTrades, availableTrades.size()); i++) {
                trades.add(availableTrades.get(i).getTradeId());
            }
        }

        return trades;
    }

    private void applySpecialTrades(WanderingTrader trader, List<String> tradeIds) {
        List<MerchantRecipe> recipes = new ArrayList<>(trader.getRecipes());

        for (String tradeId : tradeIds) {
            WanderingTraderTrade specialTrade = specialTrades.get(tradeId);
            if (specialTrade != null) {
                recipes.add(specialTrade.toMerchantRecipe());
            }
        }

        trader.setRecipes(recipes);
    }

    private void saveTraderData(WanderingTraderData data) {
        try {
            String tradesString = String.join(",", data.getAvailableTrades());

            databaseService.executeUpdate(
                "INSERT OR REPLACE INTO wandering_traders " +
                "(trader_uuid, spawn_location_world, spawn_location_x, spawn_location_y, spawn_location_z, " +
                "spawn_time, despawn_time, available_trades, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                pstmt -> {
                    pstmt.setString(1, data.getTraderId().toString());
                    pstmt.setString(2, data.getSpawnLocation().getWorld().getName());
                    pstmt.setDouble(3, data.getSpawnLocation().getX());
                    pstmt.setDouble(4, data.getSpawnLocation().getY());
                    pstmt.setDouble(5, data.getSpawnLocation().getZ());
                    pstmt.setLong(6, data.getSpawnTime());
                    pstmt.setLong(7, data.getDespawnTime());
                    pstmt.setString(8, tradesString);
                    pstmt.setLong(9, System.currentTimeMillis());
                },
                "saveTraderData"
            );
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to save wandering trader data: " + e.getMessage());
        }
    }

    private WanderingTraderData loadTraderData(UUID traderId) {
        try {
            return databaseService.executeQuery(
                "SELECT * FROM wandering_traders WHERE trader_uuid = '" + traderId.toString() + "'",
                rs -> {
                    if (rs.next()) {
                        Location location = new Location(
                            plugin.getServer().getWorld(rs.getString("spawn_location_world")),
                            rs.getDouble("spawn_location_x"),
                            rs.getDouble("spawn_location_y"),
                            rs.getDouble("spawn_location_z")
                        );

                        String tradesString = rs.getString("available_trades");
                        List<String> trades = tradesString != null && !tradesString.isEmpty() ?
                            Arrays.asList(tradesString.split(",")) : new ArrayList<>();

                        return new WanderingTraderData(
                            traderId, location,
                            rs.getLong("spawn_time"),
                            rs.getLong("despawn_time"),
                            trades
                        );
                    }
                    return null;
                },
                "loadTraderData"
            );
        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to load wandering trader data: " + e.getMessage());
            return null;
        }
    }

    /**
     * Loads cached trader data from database on startup.
     */
    public void loadCachedData() {
        try {
            long currentTime = System.currentTimeMillis();
            databaseService.executeQuery(
                "SELECT * FROM wandering_traders WHERE despawn_time > " + currentTime,
                rs -> {
                    while (rs.next()) {
                        UUID traderId = UUID.fromString(rs.getString("trader_uuid"));
                        Location location = new Location(
                            plugin.getServer().getWorld(rs.getString("spawn_location_world")),
                            rs.getDouble("spawn_location_x"),
                            rs.getDouble("spawn_location_y"),
                            rs.getDouble("spawn_location_z")
                        );

                        String tradesString = rs.getString("available_trades");
                        List<String> trades = tradesString != null && !tradesString.isEmpty() ?
                            Arrays.asList(tradesString.split(",")) : new ArrayList<>();

                        WanderingTraderData data = new WanderingTraderData(
                            traderId, location,
                            rs.getLong("spawn_time"),
                            rs.getLong("despawn_time"),
                            trades
                        );

                        if (!data.isExpired()) {
                            traderCache.put(traderId, data);
                        }
                    }
                    return null;
                },
                "loadCachedData"
            );

            // Load llama companions
            databaseService.executeQuery(
                "SELECT * FROM trader_llamas",
                rs -> {
                    while (rs.next()) {
                        UUID traderId = UUID.fromString(rs.getString("trader_uuid"));
                        UUID llamaId = UUID.fromString(rs.getString("llama_uuid"));

                        traderLlamaCache.computeIfAbsent(traderId, k -> ConcurrentHashMap.newKeySet()).add(llamaId);
                    }
                    return null;
                },
                "loadTraderLlamas"
            );

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to load cached wandering trader data: " + e.getMessage());
        }
    }

    /**
     * Cleans up expired trader data.
     */
    public void cleanupExpiredData() {
        long currentTime = System.currentTimeMillis();

        try {
            // Remove expired traders from database
            databaseService.executeUpdate(
                "DELETE FROM wandering_traders WHERE despawn_time <= " + currentTime,
                null, "cleanupExpiredTraders"
            );

            // Remove orphaned llama data
            databaseService.executeUpdate(
                "DELETE FROM trader_llamas WHERE trader_uuid NOT IN (SELECT trader_uuid FROM wandering_traders)",
                null, "cleanupOrphanedLlamas"
            );

        } catch (DatabaseException e) {
            plugin.getLogger().warning("Failed to cleanup expired wandering trader data: " + e.getMessage());
        }
    }

    /**
     * Shuts down the service and cleans up resources.
     */
    public void shutdown() {
        traderCache.clear();
        traderLlamaCache.clear();
        specialTrades.clear();
    }

    // Getters for configuration
    public boolean isWanderingTraderManagementEnabled() { return wanderingTraderManagementEnabled; }
    public int getMaxLlamasPerTrader() { return maxLlamasPerTrader; }
    public boolean isTrackLlamaCompanions() { return trackLlamaCompanions; }
    public boolean isEnableSpecialTrades() { return enableSpecialTrades; }
}