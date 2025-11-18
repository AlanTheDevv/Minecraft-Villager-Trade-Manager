package com.alan.VillagerTradeManager.platform;

import com.alan.VillagerTradeManager.scheduler.BukkitSchedulerWrapper;
import com.alan.VillagerTradeManager.scheduler.FoliaScheduler;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;


public class PlatformService {

    private final Plugin plugin;
    private PlatformType detectedPlatform;
    private TaskScheduler scheduler;

    public PlatformService(Plugin plugin) {
        this.plugin = plugin;
        detectPlatform();
        initializeScheduler();
    }

    private void detectPlatform() {
        String serverName = Bukkit.getName();
        String version = Bukkit.getVersion();

        
        if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
            plugin.getLogger().info("Server Name: " + (serverName != null ? serverName : "null"));
            plugin.getLogger().info("Server Version: " + (version != null ? version : "null"));
        }

        
        if (isFolia()) {
            detectedPlatform = PlatformType.FOLIA;
            if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                plugin.getLogger().info("Platform Detected: Folia (Region Threaded)");
            }
            return;
        }

        if (isPurpur()) {
            detectedPlatform = PlatformType.PURPUR;
            if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                plugin.getLogger().info("Platform Detected: Purpur");
            }
            return;
        }

        if (isPaper()) {
            detectedPlatform = PlatformType.PAPER;
            if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                plugin.getLogger().info("Platform Detected: Paper");
            }
            return;
        }

        detectedPlatform = PlatformType.SPIGOT;
        if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
            plugin.getLogger().info("Platform Detected: Spigot/Bukkit");
        }
    }

    private boolean isFolia() {
        try {
            
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");

            
            String serverName = Bukkit.getName();
            if (serverName != null && serverName.contains("Folia")) {
                return true;
            }

            
            
            String version = Bukkit.getVersion();
            return version != null && version.contains("Folia");
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private boolean isPaper() {
        
        String serverName = Bukkit.getName();
        String version = Bukkit.getVersion();

        
        boolean hasPaper = serverName != null && serverName.contains("Paper");
        boolean noFolia = serverName == null || !serverName.contains("Folia");
        boolean versionNoFolia = version == null || !version.contains("Folia");

        return hasPaper && noFolia && versionNoFolia;
    }

    private boolean isPurpur() {
        
        String serverName = Bukkit.getName();
        String version = Bukkit.getVersion();
        return (serverName != null && serverName.contains("Purpur")) ||
                (version != null && version.contains("Purpur"));
    }

    private void initializeScheduler() {
        switch (detectedPlatform) {
            case FOLIA:
                try {
                    scheduler = new FoliaScheduler(plugin);
                    if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                        plugin.getLogger().info("Scheduler: Folia RegionScheduler initialized");
                    }
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to initialize Folia scheduler, falling back to Bukkit: " + e.getMessage());
                    scheduler = new BukkitSchedulerWrapper(plugin);
                    if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                        plugin.getLogger().info("Scheduler: BukkitScheduler fallback initialized");
                    }
                }
                break;
            default:
                scheduler = new BukkitSchedulerWrapper(plugin);
                if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
                    plugin.getLogger().info("Scheduler: BukkitScheduler initialized");
                }
                break;
        }
    }

    public PlatformType getDetectedPlatform() {
        return detectedPlatform;
    }

    public TaskScheduler getScheduler() {
        return scheduler;
    }

    public boolean isFoliaPlatform() {
        return detectedPlatform == PlatformType.FOLIA;
    }

    
    public void executeRegionSafe(TaskScheduler taskScheduler, org.bukkit.Location location, Runnable runnable) {
        if (isFoliaPlatform() && location != null) {
            taskScheduler.runSyncAtLocation(location, runnable);
        } else {
            runnable.run();
        }
    }

    
    public void executeRegionSafeForEntity(TaskScheduler taskScheduler, org.bukkit.entity.Entity entity, Runnable runnable) {
        if (isFoliaPlatform() && entity != null) {
            taskScheduler.runSyncForEntity(entity, runnable);
        } else {
            runnable.run();
        }
    }

    public enum PlatformType {
        FOLIA,
        PAPER,
        PURPUR,
        SPIGOT
    }
}
