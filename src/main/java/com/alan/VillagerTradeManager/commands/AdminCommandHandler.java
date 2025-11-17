package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.TradeService;
import com.alan.VillagerTradeManager.validation.InputValidator;
import com.alan.VillagerTradeManager.validation.ValidationResult;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.*;


public class AdminCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;
    private final RestockService restockService;
    private final SettingsService settingsService;

    public AdminCommandHandler(VillagerTradeManager plugin, TradeService tradeService,
                              RestockService restockService, SettingsService settingsService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
        this.restockService = restockService;
        this.settingsService = settingsService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0) return false;

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "on":
                return handleOnCommand(sender);
            case "off":
                return handleOffCommand(sender);
            case "status":
                return handleStatusCommand(sender);
            case "memory":
                return handleMemoryCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            default:
                return false;
        }
    }

    @Override
    public java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> completions = Arrays.asList("on", "off", "status", "memory");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[0], completions, matches);
            Collections.sort(matches);
            return matches;
        }
        return null;
    }

    private boolean handleOnCommand(CommandSender sender) {
        if (tradeService.isTradeManagementEnabled()) {
            sender.sendMessage("§cVillager trade management is already active!");
            return true;
        }

        tradeService.setTradeManagementEnabled(true);
        settingsService.saveSettingToDatabase("trade_management_enabled", "true");
        sender.sendMessage("§aVillager trade management activated!");
        return true;
    }

    private boolean handleOffCommand(CommandSender sender) {
        if (!tradeService.isTradeManagementEnabled()) {
            sender.sendMessage("§cVillager trade management is already inactive!");
            return true;
        }

        tradeService.setTradeManagementEnabled(false);
        settingsService.saveSettingToDatabase("trade_management_enabled", "false");
        sender.sendMessage("§aVillager trade management deactivated!");
        return true;
    }

    private boolean handleStatusCommand(CommandSender sender) {
        sender.sendMessage("§7Villager trade management is currently: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
        sender.sendMessage("§7Dynamic Trade Detection: §aEnabled §7(All villager trades supported)");
        sender.sendMessage("§7Custom prices:");
        if (tradeService.getCustomPrices().isEmpty()) {
            sender.sendMessage("  §7No custom prices set");
        } else {
            for (Map.Entry<String, Integer> entry : tradeService.getCustomPrices().entrySet()) {
                String userFriendlyKey = tradeService.convertToUserFriendlyFormat(entry.getKey());
                sender.sendMessage("  §7" + userFriendlyKey + ": §a" + entry.getValue() + " §7emeralds");
            }
        }
        sender.sendMessage("§7Restock Settings:");
        sender.sendMessage("  §7Custom Restock: " + (restockService.isCustomRestockEnabled() ? "§aEnabled" : "§cDisabled"));
        sender.sendMessage("  §7Restock Interval: §a" + restockService.getRestockIntervalMinutes() + " §7minutes");
        sender.sendMessage("  §7Restock Limit: §a" + restockService.getRestockLimitPerDay() + " §7per day");
        sender.sendMessage("  §7Unlimited Restock: " + (restockService.isUnlimitedRestock() ? "§aEnabled" : "§cDisabled"));
        sender.sendMessage("  §7Instant Restock: " + (restockService.isInstantRestockEnabled() ? "§aEnabled" : "§cDisabled"));


        sender.sendMessage("§7Banned Items:");
        java.util.List<String> bannedItems = settingsService.getAllBannedItems();
        sender.sendMessage("  §7Total Banned Items: §c" + bannedItems.size());
        if (!bannedItems.isEmpty()) {
            sender.sendMessage("  §7Banned item types:");
            for (String itemType : bannedItems) {
                sender.sendMessage("    §7- §c" + itemType.toLowerCase());
            }
        }
        sender.sendMessage("§7Platform Info:");
        sender.sendMessage("  §7Platform: §a" + plugin.getPlatformService().getDetectedPlatform());
        sender.sendMessage("  §7Scheduler: §a" + plugin.getTaskScheduler().getSchedulerName());
        return true;
    }

    private boolean handleMemoryCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }

        sender.sendMessage("§6=== Memory Usage Statistics ===");

        
        Map<String, Object> tradeStats = tradeService.getCacheStatistics();
        Map<String, Object> restockStats = restockService.getCacheStatistics();

        
        sender.sendMessage("§7Trade Service Caches:");
        sender.sendMessage("  §7Villager Cache: §a" + tradeStats.get("villagerCacheSize") + " §7/ §c" + tradeStats.get("villagerCacheMax"));
        sender.sendMessage("  §7Player Cache: §a" + tradeStats.get("playerCacheSize") + " §7/ §c" + tradeStats.get("playerCacheMax"));
        sender.sendMessage("  §7Detected Trade Cache: §a" + tradeStats.get("detectedTradeCacheSize") + " §7/ §c" + tradeStats.get("detectedTradeCacheMax"));
        sender.sendMessage("  §7Custom Prices: §a" + tradeStats.get("customPricesSize") + " §7/ §c" + tradeStats.get("customPricesMax"));

        
        sender.sendMessage("§7Restock Service Caches:");
        sender.sendMessage("  §7Restock Data Cache: §a" + restockStats.get("restockCacheSize") + " §7/ §c" + restockStats.get("restockCacheMax"));

        
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        long freeMemory = runtime.freeMemory() / 1024 / 1024;
        long totalMemory = runtime.totalMemory() / 1024 / 1024;

        sender.sendMessage("§7JVM Memory Usage:");
        sender.sendMessage("  §7Used: §a" + usedMemory + "MB §7/ Total: §e" + totalMemory + "MB §7/ Max: §c" + maxMemory + "MB");
        sender.sendMessage("  §7Free: §a" + freeMemory + "MB");

        sender.sendMessage("§7Use §f/memory gc §7if you want to force garbage collection (admin only).");

        return true;
    }
}
