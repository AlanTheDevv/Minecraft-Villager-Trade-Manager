package com.alan.VillagerTradeManager.events;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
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