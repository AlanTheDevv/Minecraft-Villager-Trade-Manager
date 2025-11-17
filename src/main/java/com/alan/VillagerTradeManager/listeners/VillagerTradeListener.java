package com.alan.VillagerTradeManager.listeners;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.platform.PlatformService;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.raid.RaidFinishEvent;


public class VillagerTradeListener implements Listener {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;
    private final RestockService restockService;
    private final PlatformService platformService;

    public VillagerTradeListener(VillagerTradeManager plugin, TradeService tradeService,
                                 RestockService restockService, PlatformService platformService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
        this.restockService = restockService;
        this.platformService = platformService;
    }

    @EventHandler
    public void onVillagerInteract(PlayerInteractEntityEvent event) {
        if (!tradeService.isTradeManagementEnabled()) return;

        if (event.getRightClicked().getType() == EntityType.VILLAGER) {
            Player player = event.getPlayer();

            
            tradeService.removeHeroEffect(player);

            Villager villager = (Villager) event.getRightClicked();

            
            TaskScheduler taskScheduler = plugin.getTaskScheduler();
            
            platformService.executeRegionSafeForEntity(taskScheduler, villager, () -> tradeService.processVillagerTrades(villager));

            
            taskScheduler.runSyncLaterForEntity(villager, () -> tradeService.processVillagerTrades(villager), 1L);

            
            if (restockService.isInstantRestockEnabled()) {
                restockService.handleInstantRestock(villager, platformService, taskScheduler);
            }
        }
    }

    @EventHandler
    public void onVillagerTransform(EntityTransformEvent event) {
        if (!tradeService.isTradeManagementEnabled()) return;

        if (event.getEntity().getType() == EntityType.VILLAGER) {
            if (event.getTransformReason() == EntityTransformEvent.TransformReason.CURED) {
                Villager villager = (Villager) event.getEntity();

                
                TaskScheduler taskScheduler = plugin.getTaskScheduler();
                
                platformService.executeRegionSafeForEntity(taskScheduler, villager, () -> tradeService.processVillagerTrades(villager));
            }
        }
    }

    @EventHandler
    public void onRaidFinish(RaidFinishEvent event) {
        if (!tradeService.isTradeManagementEnabled() || !tradeService.hasRaidEvents()) return;

        
        for (Player player : event.getWinners()) {
            if (tradeService.hasHeroOfTheVillageEffect()) {
                tradeService.removeHeroEffect(player);
            }
        }
    }

    
    public void cleanup() {
        
        plugin.getLogger().fine("VillagerTradeListener cleanup completed - event handlers will be unregistered automatically by Bukkit");
    }
}

