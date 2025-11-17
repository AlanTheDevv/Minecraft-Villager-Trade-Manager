package com.alan.VillagerTradeManager.scheduler;

import com.alan.VillagerTradeManager.constants.VillagerTradeConstants;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;


public class FoliaScheduler implements TaskScheduler {

    private final Plugin plugin;

    public FoliaScheduler(Plugin plugin) {
        if (plugin == null) {
            throw new IllegalArgumentException("Plugin cannot be null");
        }
        this.plugin = plugin;
    }

    @Override
    public void runSync(Runnable task) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }

        try {
            Bukkit.getGlobalRegionScheduler().execute(plugin, task);
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTask(plugin, task);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule sync task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncLater(Runnable task, long delayTicks) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }

        try {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, (scheduledTask) -> task.run(), delayTicks);
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule delayed sync task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }
        if (periodTicks <= 0) {
            throw new IllegalArgumentException("Period ticks must be positive");
        }

        try {
            Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, (scheduledTask) -> task.run(), delayTicks, periodTicks);
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule repeating sync task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runAsync(Runnable task) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }

        try {
            Bukkit.getAsyncScheduler().runNow(plugin, (scheduledTask) -> task.run());
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule async task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runAsyncLater(Runnable task, long delayTicks) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }

        long delayMillis = (delayTicks * VillagerTradeConstants.TICKS_TO_MILLIS);
        try {
            Bukkit.getAsyncScheduler().runDelayed(plugin, (scheduledTask) -> task.run(), delayMillis, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, delayTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule async delayed task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runAsyncRepeating(Runnable task, long delayTicks, long periodTicks) {
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }
        if (periodTicks <= 0) {
            throw new IllegalArgumentException("Period ticks must be positive");
        }

        long delayMillis = (delayTicks * VillagerTradeConstants.TICKS_TO_MILLIS);
        long periodMillis = (periodTicks * VillagerTradeConstants.TICKS_TO_MILLIS);
        try {
            Bukkit.getAsyncScheduler().runAtFixedRate(plugin, (scheduledTask) -> task.run(), delayMillis, periodMillis, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            
            try {
                Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule async repeating task: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncForEntity(Entity entity, Runnable task) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null");
        }
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }

        try {
            entity.getScheduler().run(plugin, (scheduledTask) -> task.run(), null);
        } catch (Exception e) {
            
            try {
                runSync(task);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule sync task for entity: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncLaterForEntity(Entity entity, Runnable task, long delayTicks) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null");
        }
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }

        try {
            entity.getScheduler().runDelayed(plugin, (scheduledTask) -> task.run(), null, delayTicks);
        } catch (Exception e) {
            
            try {
                runSyncLater(task, delayTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule delayed sync task for entity: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncAtLocation(Location location, Runnable task) {
        if (location == null) {
            throw new IllegalArgumentException("Location cannot be null");
        }
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }

        try {
            Bukkit.getRegionScheduler().run(plugin, location, (scheduledTask) -> task.run());
        } catch (Exception e) {
            
            try {
                runSync(task);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule sync task at location: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void runSyncLaterAtLocation(Location location, Runnable task, long delayTicks) {
        if (location == null) {
            throw new IllegalArgumentException("Location cannot be null");
        }
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (delayTicks < 0) {
            throw new IllegalArgumentException("Delay ticks cannot be negative");
        }

        try {
            Bukkit.getRegionScheduler().runDelayed(plugin, location, (scheduledTask) -> task.run(), delayTicks);
        } catch (Exception e) {
            
            try {
                runSyncLater(task, delayTicks);
            } catch (Exception fallbackException) {
                plugin.getLogger().warning("Failed to schedule delayed sync task at location: " + fallbackException.getMessage());
            }
        }
    }

    @Override
    public void cancelAllTasks() {
        try {
            
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);

            
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        } catch (Exception e) {
            Bukkit.getScheduler().cancelTasks(plugin);
        }
    }

    @Override
    public String getSchedulerName() {
        return "FoliaRegionScheduler";
    }
}

