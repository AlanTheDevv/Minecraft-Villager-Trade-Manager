package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Service for managing player reputation tracking and calculations.
 * Tracks raid participation and hero villager interactions
 * to determine reputation scores that affect trade pricing.
 */
public class ReputationService {

    private final VillagerTradeManager plugin;
    private final DatabaseService databaseService;

    // Reputation score constants
    public static final int RAID_PARTICIPATION_POINTS = 50;
    public static final int HERO_VILLAGER_KILL_POINTS = -30; // Negative for killing heroes

    // Reputation tiers
    public static final int MIN_REPUTATION = -500;
    public static final int MAX_REPUTATION = 1000;
    public static final int NEUTRAL_REPUTATION = 0;

    public ReputationService(VillagerTradeManager plugin, DatabaseService databaseService) {
        this.plugin = plugin;
        this.databaseService = databaseService;
    }

    /**
     * Gets the reputation score for a player.
     */
    public int getPlayerReputation(UUID playerUuid) {
        try {
            Integer reputation = databaseService.executeQuery(
                "SELECT reputation_score FROM player_reputation WHERE player_uuid = ?",
                rs -> rs.next() ? rs.getInt("reputation_score") : 0,
                "getPlayerReputation"
            );
            return reputation != null ? reputation : 0;
        } catch (DatabaseException e) {
            logDatabaseException("Could not get player reputation", e, Level.WARNING);
            return 0;
        }
    }

    /**
     * Gets the reputation score for a player.
     */
    public int getPlayerReputation(Player player) {
        return getPlayerReputation(player.getUniqueId());
    }

    /**
     * Updates player reputation by adding points.
     */
    public void addReputationPoints(UUID playerUuid, int points) {
        databaseService.executeAsync(() -> {
            try {
                // First, try to update existing record
                int rowsAffected = databaseService.executeUpdate(
                    "UPDATE player_reputation SET reputation_score = MIN(?, reputation_score + ?), " +
                    "last_updated = ? WHERE player_uuid = ?",
                    pstmt -> {
                        int newScore = Math.max(MIN_REPUTATION,
                            Math.min(MAX_REPUTATION, getPlayerReputation(playerUuid) + points));
                        pstmt.setInt(1, MAX_REPUTATION);
                        pstmt.setInt(2, points);
                        pstmt.setLong(3, System.currentTimeMillis());
                        pstmt.setString(4, playerUuid.toString());
                    },
                    "addReputationPoints_update"
                );

                // If no record exists, insert new one
                if (rowsAffected == 0) {
                    int finalPoints = points;
                    databaseService.executeUpdate(
                        "INSERT INTO player_reputation (player_uuid, reputation_score, raid_participation_count, " +
                        "hero_villager_kills, last_updated, created_at) VALUES (?, ?, 0, 0, ?, ?)",
                        pstmt -> {
                            int newScore = Math.max(MIN_REPUTATION, Math.min(MAX_REPUTATION, finalPoints));
                            pstmt.setString(1, playerUuid.toString());
                            pstmt.setInt(2, newScore);
                            pstmt.setLong(3, System.currentTimeMillis());
                            pstmt.setLong(4, System.currentTimeMillis());
                        },
                        "addReputationPoints_insert"
                    );
                }

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Added " + points + " reputation points to player " + playerUuid +
                        " (new total: " + getPlayerReputation(playerUuid) + ")");
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not add reputation points", e, Level.SEVERE);
                return null;
            }
        }, "addReputationPoints");
    }

    /**
     * Records raid participation for a player.
     */
    public void recordRaidParticipation(UUID playerUuid) {
        databaseService.executeAsync(() -> {
            try {
                // First, try to update existing record
                int rowsAffected = databaseService.executeUpdate(
                    "UPDATE player_reputation SET reputation_score = MIN(?, reputation_score + ?), " +
                    "raid_participation_count = raid_participation_count + 1, last_updated = ? WHERE player_uuid = ?",
                    pstmt -> {
                        pstmt.setInt(1, MAX_REPUTATION);
                        pstmt.setInt(2, RAID_PARTICIPATION_POINTS);
                        pstmt.setLong(3, System.currentTimeMillis());
                        pstmt.setString(4, playerUuid.toString());
                    },
                    "recordRaidParticipation_update"
                );

                // If no record exists, insert new one
                if (rowsAffected == 0) {
                    databaseService.executeUpdate(
                        "INSERT INTO player_reputation (player_uuid, reputation_score, raid_participation_count, " +
                        "hero_villager_kills, last_updated, created_at) VALUES (?, ?, 1, 0, ?, ?)",
                        pstmt -> {
                            pstmt.setString(1, playerUuid.toString());
                            pstmt.setInt(2, RAID_PARTICIPATION_POINTS);
                            pstmt.setLong(3, System.currentTimeMillis());
                            pstmt.setLong(4, System.currentTimeMillis());
                        },
                        "recordRaidParticipation_insert"
                    );
                }

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Recorded raid participation for player " + playerUuid);
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not record raid participation", e, Level.SEVERE);
                return null;
            }
        }, "recordRaidParticipation");
    }


    /**
     * Records hero villager kill for a player (negative reputation).
     */
    public void recordHeroVillagerKill(UUID playerUuid) {
        databaseService.executeAsync(() -> {
            try {
                // First, try to update existing record
                int rowsAffected = databaseService.executeUpdate(
                    "UPDATE player_reputation SET reputation_score = MAX(?, reputation_score + ?), " +
                    "hero_villager_kills = hero_villager_kills + 1, last_updated = ? WHERE player_uuid = ?",
                    pstmt -> {
                        pstmt.setInt(1, MIN_REPUTATION);
                        pstmt.setInt(2, HERO_VILLAGER_KILL_POINTS);
                        pstmt.setLong(3, System.currentTimeMillis());
                        pstmt.setString(4, playerUuid.toString());
                    },
                    "recordHeroVillagerKill_update"
                );

                // If no record exists, insert new one
                if (rowsAffected == 0) {
                    databaseService.executeUpdate(
                        "INSERT INTO player_reputation (player_uuid, reputation_score, raid_participation_count, " +
                        "hero_villager_kills, last_updated, created_at) VALUES (?, ?, 0, 1, ?, ?)",
                        pstmt -> {
                            pstmt.setString(1, playerUuid.toString());
                            pstmt.setInt(2, HERO_VILLAGER_KILL_POINTS);
                            pstmt.setLong(3, System.currentTimeMillis());
                            pstmt.setLong(4, System.currentTimeMillis());
                        },
                        "recordHeroVillagerKill_insert"
                    );
                }

                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().fine("Recorded hero villager kill for player " + playerUuid);
                }
                return null;
            } catch (DatabaseException e) {
                logDatabaseException("Could not record hero villager kill", e, Level.SEVERE);
                return null;
            }
        }, "recordHeroVillagerKill");
    }

    /**
     * Gets reputation statistics for a player.
     */
    public PlayerReputationStats getPlayerReputationStats(UUID playerUuid) {
        try {
            return databaseService.executeQuery(
                "SELECT reputation_score, raid_participation_count, hero_villager_kills " +
                "FROM player_reputation WHERE player_uuid = ?",
                rs -> {
                    if (rs.next()) {
                        return new PlayerReputationStats(
                            rs.getInt("reputation_score"),
                            rs.getInt("raid_participation_count"),
                            rs.getInt("hero_villager_kills")
                        );
                    }
                    return new PlayerReputationStats(0, 0, 0);
                },
                "getPlayerReputationStats"
            );
        } catch (DatabaseException e) {
            logDatabaseException("Could not get player reputation stats", e, Level.WARNING);
            return new PlayerReputationStats(0, 0, 0);
        }
    }

    /**
     * Gets reputation tier for a player (used for price calculations).
     */
    public ReputationTier getReputationTier(int reputationScore) {
        if (reputationScore >= 500) return ReputationTier.HEROIC;
        if (reputationScore >= 200) return ReputationTier.TRUSTED;
        if (reputationScore >= 50) return ReputationTier.FRIENDLY;
        if (reputationScore >= -50) return ReputationTier.NEUTRAL;
        if (reputationScore >= -200) return ReputationTier.SUSPICIOUS;
        return ReputationTier.HOSTILE;
    }

    /**
     * Gets reputation tier for a player.
     */
    public ReputationTier getReputationTier(UUID playerUuid) {
        return getReputationTier(getPlayerReputation(playerUuid));
    }

    /**
     * Gets reputation tier for a player.
     */
    public ReputationTier getReputationTier(Player player) {
        return getReputationTier(player.getUniqueId());
    }

    private void logDatabaseException(String context, Exception e, Level level) {
        DatabaseException dbException = new DatabaseException(context + ": " + e.getMessage(),
                "ReputationService", "database_operation", e);
        plugin.getLogger().log(level, dbException.getMessage());
    }

    /**
     * Data class for player reputation statistics.
     */
    public static class PlayerReputationStats {
        public final int reputationScore;
        public final int raidParticipationCount;
        public final int heroVillagerKills;

        public PlayerReputationStats(int reputationScore, int raidParticipationCount,
                                   int heroVillagerKills) {
            this.reputationScore = reputationScore;
            this.raidParticipationCount = raidParticipationCount;
            this.heroVillagerKills = heroVillagerKills;
        }
    }

    /**
     * Enum representing reputation tiers that affect pricing.
     */
    public enum ReputationTier {
        HEROIC(0.7, "Heroic"),      // 30% discount
        TRUSTED(0.8, "Trusted"),    // 20% discount
        FRIENDLY(0.9, "Friendly"),  // 10% discount
        NEUTRAL(1.0, "Neutral"),    // No change
        SUSPICIOUS(1.2, "Suspicious"), // 20% markup
        HOSTILE(1.5, "Hostile");    // 50% markup

        private final double priceMultiplier;
        private final String displayName;

        ReputationTier(double priceMultiplier, String displayName) {
            this.priceMultiplier = priceMultiplier;
            this.displayName = displayName;
        }

        public double getPriceMultiplier() {
            return priceMultiplier;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}