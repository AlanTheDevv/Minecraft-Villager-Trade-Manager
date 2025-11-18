package com.alan.VillagerTradeManager.hooks;

import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

/**
 * Data container for trade event information passed to external hooks.
 */
public class TradeEventData {

    private final Player player;
    private final Villager villager;
    private final MerchantRecipe recipe;
    private final ItemStack result;
    private final int tradeTier;
    private final double xpAwarded;
    private final long timestamp;

    public TradeEventData(Player player, Villager villager, MerchantRecipe recipe,
                         ItemStack result, int tradeTier, double xpAwarded) {
        this.player = player;
        this.villager = villager;
        this.recipe = recipe;
        this.result = result.clone();
        this.tradeTier = tradeTier;
        this.xpAwarded = xpAwarded;
        this.timestamp = System.currentTimeMillis();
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

    public int getVillagerLevel() {
        return villager.getVillagerLevel();
    }
}