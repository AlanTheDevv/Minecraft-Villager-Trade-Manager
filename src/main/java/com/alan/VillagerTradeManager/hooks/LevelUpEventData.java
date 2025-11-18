package com.alan.VillagerTradeManager.hooks;

import org.bukkit.entity.Villager;

/**
 * Data container for villager level up event information passed to external hooks.
 */
public class LevelUpEventData {

    private final Villager villager;
    private final int oldLevel;
    private final int newLevel;
    private final int xpEarned;
    private final int totalXpEarned;
    private final long timestamp;

    public LevelUpEventData(Villager villager, int oldLevel, int newLevel,
                           int xpEarned, int totalXpEarned) {
        this.villager = villager;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.xpEarned = xpEarned;
        this.totalXpEarned = totalXpEarned;
        this.timestamp = System.currentTimeMillis();
    }

    public Villager getVillager() {
        return villager;
    }

    public int getOldLevel() {
        return oldLevel;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public int getXpEarned() {
        return xpEarned;
    }

    public int getTotalXpEarned() {
        return totalXpEarned;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getVillagerProfession() {
        if (villager.getProfession() == null) {
            return "none";
        }
        try {
            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {
            return villager.getProfession().toString().toLowerCase();
        }
    }

    public String getVillagerId() {
        return villager.getUniqueId().toString();
    }
}