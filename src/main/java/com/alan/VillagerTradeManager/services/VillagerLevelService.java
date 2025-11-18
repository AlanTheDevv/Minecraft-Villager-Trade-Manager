package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.entity.Villager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Service for managing villager level progression and XP tracking.
 * Handles XP awarding, level advancement, and trade availability based on villager levels.
 */
public class VillagerLevelService {

    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;

    // XP requirements for each level (cumulative)
    private static final int[] LEVEL_XP_REQUIREMENTS = {
        0,      // Level 1
        10,     // Level 2
        70,     // Level 3
        150,    // Level 4
        250     // Level 5 (max)
    };

    // XP awarded per trade based on trade tier
    private static final Map<Integer, Integer> TRADE_XP_REWARDS = new HashMap<>();

    static {
        TRADE_XP_REWARDS.put(1, 1);  // Novice trades
        TRADE_XP_REWARDS.put(2, 2);  // Apprentice trades
        TRADE_XP_REWARDS.put(3, 3);  // Journeyman trades
        TRADE_XP_REWARDS.put(4, 5);  // Expert trades
        TRADE_XP_REWARDS.put(5, 8);  // Master trades
    }

    // Cache for villager progression data
    private final Map<UUID, VillagerProgression> progressionCache = new ConcurrentHashMap<>();
    private static final long CACHE_TIMEOUT_MS = 300000L; // 5 minutes

    // Configuration fields
    private int[] xpRequirements;
    private int[] xpRewards;
    private boolean enabled;
    private boolean hideUnavailableTrades;
    private double xpMultiplier;
    private final Map<UUID, VillagerProgression> cache;

    /**
     * Represents a villager's progression data.
     */
    public static class VillagerProgression {
        private final UUID villagerId;
        private int currentXp;
        private int currentLevel;
        private int totalXpEarned;
        private String profession;
        private long lastUpdated;

        public VillagerProgression(UUID villagerId, int currentXp, int currentLevel,
                                 int totalXpEarned, String profession, long lastUpdated) {
            this.villagerId = villagerId;
            this.currentXp = currentXp;
            this.currentLevel = currentLevel;
            this.totalXpEarned = totalXpEarned;
            this.profession = profession;
            this.lastUpdated = lastUpdated;
        }

        // Getters
        public UUID getVillagerId() { return villagerId; }
        public int getCurrentXp() { return currentXp; }
        public int getCurrentLevel() { return currentLevel; }
        public int getTotalXpEarned() { return totalXpEarned; }
        public String getProfession() { return profession; }
        public long getLastUpdated() { return lastUpdated; }

        // Setters
        public void setCurrentXp(int currentXp) { this.currentXp = currentXp; }
        public void setCurrentLevel(int currentLevel) { this.currentLevel = currentLevel; }
        public void setTotalXpEarned(int totalXpEarned) { this.totalXpEarned = totalXpEarned; }
        public void setProfession(String profession) { this.profession = profession; }
        public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }

        public boolean isExpired() {
            return System.currentTimeMillis() - lastUpdated > CACHE_TIMEOUT_MS;
        }

        /**
         * Gets the XP required for the next level.
         */
        public int getXpForNextLevel() {
            // This method needs access to the service's xpRequirements
            // For now, return a placeholder - will be overridden in service methods
            return Integer.MAX_VALUE;
        }

        /**
         * Gets the total XP required to reach the next level.
         */
        public int getTotalXpForNextLevel() {
            // This method needs access to the service's xpRequirements
            // For now, return a placeholder - will be overridden in service methods
            return Integer.MAX_VALUE;
        }
    }

    public VillagerLevelService(VillagerTradeManager plugin, DatabaseService databaseService) {
        this.plugin = plugin;
        this.databaseService = databaseService;
        this.cache = new ConcurrentHashMap<>();

        // Load configuration
        loadConfiguration();

        // Initialize cache cleanup task
        startCacheCleanupTask();
    }

    private void loadConfiguration() {
        // Load XP requirements from config
        this.xpRequirements = new int[6]; // Index 0 unused, 1-5 for levels
        this.xpRequirements[1] = plugin.getConfig().getInt("level_progression.xp_requirements.level_1", 0);
        this.xpRequirements[2] = plugin.getConfig().getInt("level_progression.xp_requirements.level_2", 100);
        this.xpRequirements[3] = plugin.getConfig().getInt("level_progression.xp_requirements.level_3", 250);
        this.xpRequirements[4] = plugin.getConfig().getInt("level_progression.xp_requirements.level_4", 500);
        this.xpRequirements[5] = plugin.getConfig().getInt("level_progression.xp_requirements.level_5", 1000);

        // Load XP rewards from config
        this.xpRewards = new int[6]; // Index 0 unused, 1-5 for tiers
        this.xpRewards[1] = plugin.getConfig().getInt("level_progression.xp_rewards.tier_1", 5);
        this.xpRewards[2] = plugin.getConfig().getInt("level_progression.xp_rewards.tier_2", 10);
        this.xpRewards[3] = plugin.getConfig().getInt("level_progression.xp_rewards.tier_3", 15);
        this.xpRewards[4] = plugin.getConfig().getInt("level_progression.xp_rewards.tier_4", 20);
        this.xpRewards[5] = plugin.getConfig().getInt("level_progression.xp_rewards.tier_5", 25);

        // Load other settings
        this.enabled = plugin.getConfig().getBoolean("level_progression.enabled", true);
        this.hideUnavailableTrades = plugin.getConfig().getBoolean("level_progression.trade_availability.hide_unavailable_trades", true);
        this.xpMultiplier = plugin.getConfig().getDouble("level_progression.bonuses.xp_multiplier", 1.0);
    }

    private void startCacheCleanupTask() {
        // Schedule cache cleanup every 5 minutes (only if server is available)
        if (plugin.getServer() != null) {
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
                long currentTime = System.currentTimeMillis();
                cache.entrySet().removeIf(entry ->
                    currentTime - entry.getValue().getLastUpdated() > CACHE_TIMEOUT_MS);
            }, 6000L, 6000L); // 5 minutes in ticks
        }
    }

    /**
     * Gets or creates villager progression data.
     */
    public VillagerProgression getVillagerProgression(Villager villager) throws DatabaseException {
        UUID villagerId = villager.getUniqueId();

        // Check cache first
        VillagerProgression cached = progressionCache.get(villagerId);
        if (cached != null && !cached.isExpired()) {
            return cached;
        }

        // Load from database
        VillagerProgression progression = loadVillagerProgression(villagerId);
        if (progression == null) {
            // Create new progression data
            String profession = getVillagerProfession(villager);
            long now = System.currentTimeMillis();
            progression = new VillagerProgression(villagerId, 0, 1, 0, profession, now);
            saveVillagerProgression(progression);
        }

        // Update profession if changed
        String currentProfession = getVillagerProfession(villager);
        if (!currentProfession.equals(progression.getProfession())) {
            progression.setProfession(currentProfession);
            saveVillagerProgression(progression);
        }

        // Cache the result
        cache.put(villagerId, progression);
        return progression;
    }

    /**
     * Awards XP to a villager for completing a trade.
     */
    public void awardXpForTrade(Villager villager, int tradeTier) throws DatabaseException {
        if (!enabled) {
            return;
        }

        VillagerProgression progression = getVillagerProgression(villager);
        int baseXpReward = xpRewards[Math.min(tradeTier, xpRewards.length - 1)];
        int xpReward = (int) Math.round(baseXpReward * xpMultiplier);

        progression.setCurrentXp(progression.getCurrentXp() + xpReward);
        progression.setTotalXpEarned(progression.getTotalXpEarned() + xpReward);
        progression.setLastUpdated(System.currentTimeMillis());

        // Check for level advancement
        checkLevelAdvancement(progression);

        saveVillagerProgression(progression);
        cache.put(villager.getUniqueId(), progression);

        if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
            plugin.getLogger().fine("Awarded " + xpReward + " XP to villager " + villager.getUniqueId() +
                " (Level: " + progression.getCurrentLevel() + ", XP: " + progression.getCurrentXp() + ")");
        }
    }

    /**
     * Checks if the villager should advance to the next level.
     */
    private void checkLevelAdvancement(VillagerProgression progression) {
        int oldLevel = progression.getCurrentLevel();
        while (progression.getCurrentLevel() < xpRequirements.length - 1 &&
                progression.getCurrentXp() >= xpRequirements[progression.getCurrentLevel()]) {

            progression.setCurrentLevel(progression.getCurrentLevel() + 1);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Villager " + progression.getVillagerId() + " advanced to level " +
                    progression.getCurrentLevel());
            }
        }

        // Fire level up event if level actually increased
        if (progression.getCurrentLevel() > oldLevel) {
            try {
                Villager villager = plugin.getServer().getEntity(progression.getVillagerId()) instanceof Villager ?
                    (Villager) plugin.getServer().getEntity(progression.getVillagerId()) : null;
                if (villager != null) {
                    // Fire custom event
                    if (plugin.getCustomEventListener() != null) {
                        plugin.getCustomEventListener().fireVillagerLevelUpEvent(
                            villager,
                            oldLevel,
                            progression.getCurrentLevel(),
                            progression.getCurrentXp() - xpRequirements[oldLevel],
                            progression.getTotalXpEarned()
                        );
                    }

                    // Fire hook
                    if (plugin.getTradeHookManager() != null) {
                        plugin.getTradeHookManager().fireLevelUpEvent(
                            villager,
                            oldLevel,
                            progression.getCurrentLevel(),
                            progression.getCurrentXp() - xpRequirements[oldLevel],
                            progression.getTotalXpEarned()
                        );
                    }
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to fire level up event/hook: " + e.getMessage());
            }
        }
    }

    /**
     * Checks if a trade tier is available for the villager's current level.
     */
    public boolean isTradeTierAvailable(Villager villager, int tradeTier) throws DatabaseException {
        if (!isLevelProgressionEnabled()) {
            return true; // All trades available if progression is disabled
        }

        VillagerProgression progression = getVillagerProgression(villager);
        return tradeTier <= progression.getCurrentLevel();
    }

    /**
     * Gets the maximum trade tier available for the villager.
     */
    public int getMaxTradeTier(Villager villager) throws DatabaseException {
        if (!isLevelProgressionEnabled()) {
            return 5; // All tiers available
        }

        VillagerProgression progression = getVillagerProgression(villager);
        return Math.min(progression.getCurrentLevel(), 5);
    }

    /**
     * Manually sets a villager's level (admin command).
     */
    public void setVillagerLevel(Villager villager, int level) throws DatabaseException {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Level must be between 1 and 5");
        }

        VillagerProgression progression = getVillagerProgression(villager);
        progression.setCurrentLevel(level);
        progression.setCurrentXp(xpRequirements[level]);
        progression.setLastUpdated(System.currentTimeMillis());

        saveVillagerProgression(progression);
        cache.put(villager.getUniqueId(), progression);
    }

    /**
     * Manually adds XP to a villager (admin command).
     */
    public void addVillagerXp(Villager villager, int xpAmount) throws DatabaseException {
        if (xpAmount < 0) {
            throw new IllegalArgumentException("XP amount must be positive");
        }

        VillagerProgression progression = getVillagerProgression(villager);
        progression.setCurrentXp(progression.getCurrentXp() + xpAmount);
        progression.setTotalXpEarned(progression.getTotalXpEarned() + xpAmount);
        progression.setLastUpdated(System.currentTimeMillis());

        checkLevelAdvancement(progression);

        saveVillagerProgression(progression);
        progressionCache.put(villager.getUniqueId(), progression);
    }

    /**
     * Resets a villager's progression (admin command).
     */
    public void resetVillagerProgression(Villager villager) throws DatabaseException {
        UUID villagerId = villager.getUniqueId();
        String profession = getVillagerProfession(villager);
        long now = System.currentTimeMillis();

        VillagerProgression progression = new VillagerProgression(villagerId, 0, 1, 0, profession, now);
        saveVillagerProgression(progression);
        progressionCache.put(villagerId, progression);
    }

    /**
     * Loads villager progression from database.
     */
    private VillagerProgression loadVillagerProgression(UUID villagerId) throws DatabaseException {
        return databaseService.executeQuery(
            "SELECT current_xp, current_level, total_xp_earned, profession, last_updated, created_at " +
            "FROM villager_progression WHERE villager_uuid = '" + villagerId.toString() + "'",
            rs -> {
                if (rs.next()) {
                    return new VillagerProgression(
                        villagerId,
                        rs.getInt("current_xp"),
                        rs.getInt("current_level"),
                        rs.getInt("total_xp_earned"),
                        rs.getString("profession"),
                        rs.getLong("last_updated")
                    );
                }
                return null;
            },
            "loadVillagerProgression"
        );
    }

    /**
     * Saves villager progression to database.
     */
    private void saveVillagerProgression(VillagerProgression progression) throws DatabaseException {
        long now = System.currentTimeMillis();

        databaseService.executeUpdate(
            "INSERT OR REPLACE INTO villager_progression " +
            "(villager_uuid, current_xp, current_level, total_xp_earned, profession, last_updated, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)",
            pstmt -> {
                pstmt.setString(1, progression.getVillagerId().toString());
                pstmt.setInt(2, progression.getCurrentXp());
                pstmt.setInt(3, progression.getCurrentLevel());
                pstmt.setInt(4, progression.getTotalXpEarned());
                pstmt.setString(5, progression.getProfession());
                pstmt.setLong(6, now);
                pstmt.setLong(7, progression.getLastUpdated() == 0 ? now : progression.getLastUpdated());
            },
            "saveVillagerProgression"
        );
    }

    /**
     * Gets the villager's profession as a string.
     */
    private String getVillagerProfession(Villager villager) {
        if (villager.getProfession() == null) {
            return "none";
        }

        try {
            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {
            try {
                return villager.getProfession().toString().toLowerCase();
            } catch (Exception ex) {
                return "none";
            }
        }
    }

    /**
     * Checks if level progression is enabled in config.
     */
    private boolean isLevelProgressionEnabled() {
        return plugin.getConfig().getBoolean("level_progression.enabled", true);
    }

    /**
     * Gets XP requirements for all levels.
     */
    public int[] getLevelXpRequirements() {
        return xpRequirements.clone();
    }

    /**
     * Gets XP reward for a trade tier.
     */
    public int getXpRewardForTradeTier(int tier) {
        return xpRewards[Math.min(tier, xpRewards.length - 1)];
    }

    /**
     * Checks if level progression is enabled.
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Cleans up expired cache entries.
     */
    public void cleanupCache() {
        cache.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }

    /**
     * Gets cache statistics.
     */
    public Map<String, Object> getCacheStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("progressionCacheSize", cache.size());
        stats.put("progressionCacheMaxAge", CACHE_TIMEOUT_MS);
        return stats;
    }
}