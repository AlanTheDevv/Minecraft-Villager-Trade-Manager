package com.alan.VillagerTradeManager.events;

import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

/**
 * Event fired when a player completes a trade with a villager.
 * This event is fired after the trade has been processed and XP has been awarded.
 */
public class VillagerTradeEvent extends Event {

    private static final HandlerList handlers = new HandlerList();

    private final Player player;
    private final Villager villager;
    private final MerchantRecipe recipe;
    private final ItemStack result;
    private final int tradeTier;
    private final double xpAwarded;
    private final boolean cancelled;

    public VillagerTradeEvent(Player player, Villager villager, MerchantRecipe recipe,
                            ItemStack result, int tradeTier, double xpAwarded) {
        this.player = player;
        this.villager = villager;
        this.recipe = recipe;
        this.result = result.clone();
        this.tradeTier = tradeTier;
        this.xpAwarded = xpAwarded;
        this.cancelled = false;
    }

    /**
     * Get the player who completed the trade.
     */
    public Player getPlayer() {
        return player;
    }

    /**
     * Get the villager involved in the trade.
     */
    public Villager getVillager() {
        return villager;
    }

    /**
     * Get the merchant recipe used in the trade.
     */
    public MerchantRecipe getRecipe() {
        return recipe;
    }

    /**
     * Get the result item from the trade.
     */
    public ItemStack getResult() {
        return result.clone();
    }

    /**
     * Get the trade tier (1-5, corresponding to villager levels).
     */
    public int getTradeTier() {
        return tradeTier;
    }

    /**
     * Get the amount of XP awarded for this trade.
     */
    public double getXpAwarded() {
        return xpAwarded;
    }

    /**
     * Check if this event is cancelled.
     */
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}