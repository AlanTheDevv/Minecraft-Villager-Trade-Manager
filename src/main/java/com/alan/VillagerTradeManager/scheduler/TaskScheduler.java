package com.alan.VillagerTradeManager.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;


public interface TaskScheduler {

    
    void runSync(Runnable task);

    
    void runSyncLater(Runnable task, long delayTicks);

    
    void runSyncRepeating(Runnable task, long delayTicks, long periodTicks);

    
    void runAsync(Runnable task);

    
    void runAsyncLater(Runnable task, long delayTicks);

    
    void runAsyncRepeating(Runnable task, long delayTicks, long periodTicks);

    
    void runSyncForEntity(Entity entity, Runnable task);

    
    void runSyncLaterForEntity(Entity entity, Runnable task, long delayTicks);

    
    void runSyncAtLocation(Location location, Runnable task);

    
    void runSyncLaterAtLocation(Location location, Runnable task, long delayTicks);

    
    void cancelAllTasks();

    
    String getSchedulerName();
}
