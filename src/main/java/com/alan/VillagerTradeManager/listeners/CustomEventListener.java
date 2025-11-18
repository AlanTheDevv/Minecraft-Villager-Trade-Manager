package com.alan.VillagerTradeManager.listeners;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.events.VillagerLevelUpEvent;
import com.alan.VillagerTradeManager.events.VillagerTradeEvent;
import com.alan.VillagerTradeManager.services.VillagerLevelService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;

/**
 * Listener for firing custom events related to villager trades and level ups.
 * This listener monitors various events to detect when trades are completed
 * and when villagers level up.
 */
public class CustomEventListener implements Listener {

    private final VillagerTradeManager plugin;

    public CustomEventListener(VillagerTradeManager plugin) {
        this.plugin = plugin;
    }

    /**
     * Monitor inventory clicks in merchant interfaces to detect trade completions.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        // Only process merchant inventories
        if (!(event.getInventory() instanceof MerchantInventory)) {
            return;
        }

        MerchantInventory merchantInv = (MerchantInventory) event.getInventory();
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        Villager villager = (Villager) merchantInv.getHolder();

        if (villager == null) {
            return;
        }

        // Check if this is a result slot click (trade completion)
        if (event.getSlotType() == InventoryType.SlotType.RESULT) {
            MerchantRecipe selectedRecipe = merchantInv.getSelectedRecipe();
            if (selectedRecipe != null) {
                // Fire custom trade event
                fireVillagerTradeEvent(player, villager, selectedRecipe);
            }
        }
    }

    /**
     * Monitor item pickups to detect when trade results are collected.
     * This is an alternative way to detect trade completions.
     */
    @EventHandler
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getEntity();

        // Check if this player recently interacted with a villager
        // This is a simplified approach - in a more complex implementation,
        // we'd track recent villager interactions per player
        if (hasRecentVillagerInteraction(player)) {
            // This could be a trade result, but we can't easily determine
            // which villager or trade it was from
            plugin.getLogger().fine("Player " + player.getName() + " picked up item that might be a trade result");
        }
    }

    /**
     * Fire a custom villager trade event.
     */
    private void fireVillagerTradeEvent(Player player, Villager villager, MerchantRecipe recipe) {
        try {
            // Determine trade tier based on villager level
            int tradeTier = Math.min(villager.getVillagerLevel(), 5);

            // Calculate XP awarded (simplified calculation)
            int xpAwarded = calculateXpForTrade(recipe, tradeTier);

            // Create and fire the event
            VillagerTradeEvent tradeEvent = new VillagerTradeEvent(
                player, villager, recipe, recipe.getResult(), tradeTier, xpAwarded
            );

            Bukkit.getPluginManager().callEvent(tradeEvent);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Fired VillagerTradeEvent for player " + player.getName() +
                    " with villager " + villager.getUniqueId());
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to fire villager trade event: " + e.getMessage());
        }
    }

    /**
     * Check if a player has recently interacted with a villager.
     * This is a simplified implementation.
     */
    private boolean hasRecentVillagerInteraction(Player player) {
        // In a full implementation, we'd track recent villager interactions
        // For now, return true if the player is near any villagers
        return player.getNearbyEntities(10, 10, 10).stream()
            .anyMatch(entity -> entity instanceof Villager);
    }

    /**
     * Calculate XP awarded for a trade (simplified).
     */
    private int calculateXpForTrade(MerchantRecipe recipe, int tradeTier) {
        // Base XP based on trade tier
        int baseXp = switch (tradeTier) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 3;
            case 4 -> 5;
            case 5 -> 8;
            default -> 1;
        };

        // Bonus XP for valuable trades (those requiring emeralds)
        long emeraldCost = recipe.getIngredients().stream()
            .filter(item -> item.getType().toString().contains("EMERALD"))
            .mapToLong(item -> item.getAmount())
            .sum();

        return baseXp + (int) (emeraldCost / 2);
    }

    /**
     * Fire a villager level up event.
     * This should be called from the VillagerLevelService when a level up occurs.
     */
    public void fireVillagerLevelUpEvent(Villager villager, int oldLevel, int newLevel,
                                       int xpEarned, int totalXpEarned) {
        try {
            VillagerLevelUpEvent levelUpEvent = new VillagerLevelUpEvent(
                villager, oldLevel, newLevel, xpEarned, totalXpEarned
            );

            Bukkit.getPluginManager().callEvent(levelUpEvent);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Fired VillagerLevelUpEvent for villager " +
                    villager.getUniqueId() + " from level " + oldLevel + " to " + newLevel);
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to fire villager level up event: " + e.getMessage());
        }
    }
}