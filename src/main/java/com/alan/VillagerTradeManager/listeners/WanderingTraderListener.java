package com.alan.VillagerTradeManager.listeners;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.WanderingTraderService;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntitySpawnEvent;

/**
 * Listener for wandering trader events including spawn, death, and llama companion management.
 */
public class WanderingTraderListener implements Listener {

    private final VillagerTradeManager plugin;
    private final WanderingTraderService wanderingTraderService;

    public WanderingTraderListener(VillagerTradeManager plugin, WanderingTraderService wanderingTraderService) {
        this.plugin = plugin;
        this.wanderingTraderService = wanderingTraderService;
    }

    /**
     * Handles wandering trader spawn events.
     */
    @EventHandler
    public void onWanderingTraderSpawn(EntitySpawnEvent event) {
        Entity entity = event.getEntity();

        if (entity instanceof WanderingTrader) {
            WanderingTrader trader = (WanderingTrader) entity;

            // Register the wandering trader
            wanderingTraderService.registerWanderingTrader(trader);

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Wandering trader spawned at: " +
                    event.getLocation().getBlockX() + ", " +
                    event.getLocation().getBlockY() + ", " +
                    event.getLocation().getBlockZ());
            }
        } else if (entity instanceof Llama) {
            Llama llama = (Llama) entity;

            // Check if this llama is near a wandering trader (likely a companion)
            for (Entity nearbyEntity : llama.getNearbyEntities(10, 10, 10)) {
                if (nearbyEntity instanceof WanderingTrader) {
                    WanderingTrader trader = (WanderingTrader) nearbyEntity;

                    // Register as companion
                    wanderingTraderService.registerLlamaCompanion(trader, llama);

                    if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                        plugin.getLogger().fine("Llama companion spawned for wandering trader: " +
                            trader.getUniqueId().toString().substring(0, 8));
                    }
                    break;
                }
            }
        }
    }

    /**
     * Handles entity death events for wandering traders and their companions.
     */
    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();

        if (entity instanceof WanderingTrader) {
            WanderingTrader trader = (WanderingTrader) entity;

            // Unregister the wandering trader
            wanderingTraderService.unregisterWanderingTrader(trader.getUniqueId());

            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Wandering trader died/removed: " +
                    trader.getUniqueId().toString().substring(0, 8));
            }
        } else if (entity instanceof Llama) {
            Llama llama = (Llama) entity;

            // Note: We don't need to explicitly unregister llamas as they're tracked
            // per trader and will be cleaned up when the trader is unregistered
            if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                plugin.getLogger().fine("Llama companion died/removed: " +
                    llama.getUniqueId().toString().substring(0, 8));
            }
        }
    }

    /**
     * Handles chunk unload events to ensure proper cleanup.
     * Note: This uses a more complex event system that may not be available in all server versions.
     */
    @EventHandler
    public void onChunkUnload(org.bukkit.event.world.ChunkUnloadEvent event) {
        // Check for wandering traders in the unloading chunk
        for (Entity entity : event.getChunk().getEntities()) {
            if (entity instanceof WanderingTrader) {
                WanderingTrader trader = (WanderingTrader) entity;

                // If the trader is still valid and not despawning naturally,
                // we might want to preserve its data for when it respawns
                if (trader.isValid()) {
                    // The trader data will be preserved in the database
                    // and can be restored if the trader respawns in the same location
                    if (plugin.getConfig().getBoolean("logging.debug_trades", false)) {
                        plugin.getLogger().fine("Wandering trader in unloading chunk: " +
                            trader.getUniqueId().toString().substring(0, 8));
                    }
                }
            }
        }
    }
}