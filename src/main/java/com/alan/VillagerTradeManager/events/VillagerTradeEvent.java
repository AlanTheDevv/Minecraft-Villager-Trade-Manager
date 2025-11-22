package com.alan.VillagerTradeManager.events;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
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
    public Player getPlayer() {
        return player;
    }
    public Villager getVillager() {
        return villager;
    }
    public MerchantRecipe getRecipe() {
        return recipe;
    }
    public ItemStack getResult() {
        return result.clone();
    }
    public int getTradeTier() {
        return tradeTier;
    }
    public double getXpAwarded() {
        return xpAwarded;
    }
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