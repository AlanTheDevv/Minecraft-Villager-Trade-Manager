package com.alan.VillagerTradeManager.events;

import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Event fired when a villager levels up through trading.
 * This event is fired after the villager has successfully advanced to a new level.
 */
public class VillagerLevelUpEvent extends Event {

    private static final HandlerList handlers = new HandlerList();

    private final Villager villager;
    private final int oldLevel;
    private final int newLevel;
    private final int xpEarned;
    private final int totalXpEarned;

    public VillagerLevelUpEvent(Villager villager, int oldLevel, int newLevel,
                              int xpEarned, int totalXpEarned) {
        this.villager = villager;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.xpEarned = xpEarned;
        this.totalXpEarned = totalXpEarned;
    }

    /**
     * Get the villager that leveled up.
     */
    public Villager getVillager() {
        return villager;
    }

    /**
     * Get the villager's level before leveling up.
     */
    public int getOldLevel() {
        return oldLevel;
    }

    /**
     * Get the villager's new level after leveling up.
     */
    public int getNewLevel() {
        return newLevel;
    }

    /**
     * Get the XP earned in the trade that caused the level up.
     */
    public int getXpEarned() {
        return xpEarned;
    }

    /**
     * Get the villager's total XP earned across all trades.
     */
    public int getTotalXpEarned() {
        return totalXpEarned;
    }

    /**
     * Get the villager's profession.
     */
    public String getProfession() {
        if (villager.getProfession() == null) {
            return "none";
        }
        try {
            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {
            return villager.getProfession().toString().toLowerCase();
        }
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}