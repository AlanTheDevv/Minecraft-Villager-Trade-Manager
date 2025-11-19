package com.alan.VillagerTradeManager.listeners;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.ReputationService;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.raid.RaidFinishEvent;


public class VillagerTradeListener implements Listener {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;
    private final RestockService restockService;
    private final PlatformService platformService;
    private final ReputationService reputationService;

    public VillagerTradeListener(VillagerTradeManager plugin, TradeService tradeService,
                                  RestockService restockService, PlatformService platformService,
                                  ReputationService reputationService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
        this.restockService = restockService;
        this.platformService = platformService;
        this.reputationService = reputationService;
    }

    @EventHandler
    public void onVillagerInteract(PlayerInteractEntityEvent event) {
        if (!tradeService.isTradeManagementEnabled()) return;

        if (event.getRightClicked().getType() == EntityType.VILLAGER) {
            Player player = event.getPlayer();

            // Remove hero effect immediately (lightweight operation)
            tradeService.removeHeroEffect(player);

            Villager villager = (Villager) event.getRightClicked();

            // Defer heavy trade processing to avoid blocking main thread
            // Processing will happen during the next periodic trade monitor cycle
            // This eliminates the job assignment delay experienced by players

            // Handle instant restock if enabled (also deferred for performance)
            if (restockService.isInstantRestockEnabled()) {
                TaskScheduler taskScheduler = plugin.getTaskScheduler();
                platformService.executeRegionSafeForEntity(taskScheduler, villager, () -> restockService.handleInstantRestock(villager, platformService, taskScheduler));
            }
        }
    }

    @EventHandler
    public void onVillagerTransform(EntityTransformEvent event) {
        if (!tradeService.isTradeManagementEnabled()) return;

        if (event.getEntity().getType() == EntityType.VILLAGER) {
            if (event.getTransformReason() == EntityTransformEvent.TransformReason.CURED) {
                Villager villager = (Villager) event.getEntity();

                // Defer trade processing for cured villagers to avoid blocking
                // The periodic trade monitor will handle this villager in the next cycle
                // This prevents delays during the curing process
            }
        }
    }

    @EventHandler
    public void onVillagerDeath(EntityDeathEvent event) {
        if (!tradeService.isTradeManagementEnabled()) return;

        if (event.getEntity().getType() == EntityType.VILLAGER) {
            Villager villager = (Villager) event.getEntity();

            // Check if this was a hero villager (has Hero of the Village effect)
            if (villager.hasPotionEffect(org.bukkit.potion.PotionEffectType.HERO_OF_THE_VILLAGE)) {
                // Find the player who killed the hero villager
                if (event.getEntity().getLastDamageCause() instanceof EntityDamageByEntityEvent) {
                    EntityDamageByEntityEvent damageEvent = (EntityDamageByEntityEvent) event.getEntity().getLastDamageCause();
                    if (damageEvent.getDamager() instanceof org.bukkit.entity.Player) {
                        org.bukkit.entity.Player killer = (org.bukkit.entity.Player) damageEvent.getDamager();
                        reputationService.recordHeroVillagerKill(killer.getUniqueId());
                    }
                }
            }
        }
    }

    @EventHandler
    public void onRaidFinish(RaidFinishEvent event) {
        if (!tradeService.isTradeManagementEnabled() || !tradeService.hasRaidEvents()) return;

        // Record raid participation for reputation tracking
        for (Player player : event.getWinners()) {
            reputationService.recordRaidParticipation(player.getUniqueId());

            if (tradeService.hasHeroOfTheVillageEffect()) {
                tradeService.removeHeroEffect(player);
            }
        }
    }

    
    public void cleanup() {
        
        plugin.getLogger().fine("VillagerTradeListener cleanup completed - event handlers will be unregistered automatically by Bukkit");
    }
}

