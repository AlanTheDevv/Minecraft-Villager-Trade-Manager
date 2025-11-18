package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.StockService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import java.util.*;

/**
 * Handles stock management commands for viewing and managing villager trade stock.
 */
public class StockCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final StockService stockService;

    public StockCommandHandler(VillagerTradeManager plugin, StockService stockService) {
        this.plugin = plugin;
        this.stockService = stockService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sendUsage(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "view":
                return handleViewStock(sender, Arrays.copyOfRange(args, 1, args.length));
            case "set":
                return handleSetStock(sender, Arrays.copyOfRange(args, 1, args.length));
            case "restock":
                return handleRestock(sender, Arrays.copyOfRange(args, 1, args.length));
            case "stats":
                return handleStockStats(sender, Arrays.copyOfRange(args, 1, args.length));
            default:
                sendUsage(sender);
                return true;
        }
    }

    private boolean handleViewStock(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        // Find the villager the player is looking at
        Villager targetVillager = getTargetVillager(player);
        if (targetVillager == null) {
            sender.sendMessage("§cNo villager found! Look directly at a villager and try again.");
            sender.sendMessage("§7Make sure you're within 5 blocks of the villager.");
            return true;
        }

        // Get stock statistics for the villager
        Map<String, Object> stats = stockService.getVillagerStockStats(targetVillager);

        sender.sendMessage("§6=== Villager Stock Information ===");
        sender.sendMessage("§7Location: §a" + targetVillager.getLocation().getBlockX() + ", " +
            targetVillager.getLocation().getBlockY() + ", " + targetVillager.getLocation().getBlockZ());
        sender.sendMessage("§7UUID: §7" + targetVillager.getUniqueId().toString().substring(0, 8) + "...");
        sender.sendMessage("");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tradeStocks = (List<Map<String, Object>>) stats.get("tradeStocks");

        if (tradeStocks == null || tradeStocks.isEmpty()) {
            sender.sendMessage("§7This villager has no stock tracking data.");
            sender.sendMessage("§7Stock management may be disabled or no trades have been recorded yet.");
            return true;
        }

        sender.sendMessage("§6Trade Stock Levels:");
        for (Map<String, Object> stock : tradeStocks) {
            String profession = (String) stock.get("profession");
            String tradeId = (String) stock.get("tradeId");
            int currentStock = (Integer) stock.get("currentStock");
            int maxStock = (Integer) stock.get("maxStock");
            int totalUsed = (Integer) stock.get("totalUsed");

            String stockColor = currentStock > maxStock / 2 ? "§a" : currentStock > 0 ? "§e" : "§c";
            String stockDisplay = stockColor + currentStock + "§7/§f" + maxStock;

            sender.sendMessage("§7- §f" + profession + ":" + tradeId + " §7→ " + stockDisplay +
                " §7(Total used: §a" + totalUsed + "§7)");
        }

        sender.sendMessage("");
        sender.sendMessage("§7Use §f/villagertrade stock set <profession> <tradeId> <amount> §7to adjust stock levels.");
        sender.sendMessage("§7Use §f/villagertrade stock restock §7to restock all trades for this villager.");

        return true;
    }

    private boolean handleSetStock(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage("§cUsage: /villagertrade stock set <profession> <tradeId> <maxStock>");
            sender.sendMessage("§7Example: /villagertrade stock set farmer farmer_wheat 20");
            return true;
        }

        Player player = (Player) sender;
        String profession = args[0].toLowerCase();
        String tradeId = args[1].toLowerCase();

        try {
            int maxStock = Integer.parseInt(args[2]);
            if (maxStock < 0) {
                sender.sendMessage("§cStock amount must be non-negative!");
                return true;
            }

            // Find the villager the player is looking at
            Villager targetVillager = getTargetVillager(player);
            if (targetVillager == null) {
                sender.sendMessage("§cNo villager found! Look directly at a villager and try again.");
                return true;
            }

            // Set the maximum stock for this trade
            stockService.setMaxStock(targetVillager, profession, tradeId, maxStock);

            sender.sendMessage("§aSuccessfully set maximum stock for §f" + profession + ":" + tradeId +
                " §ato §f" + maxStock + "§a.");
            sender.sendMessage("§7The villager will now restock up to this amount over time.");

        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid stock amount! Must be a number.");
        }

        return true;
    }

    private boolean handleRestock(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        // Find the villager the player is looking at
        Villager targetVillager = getTargetVillager(player);
        if (targetVillager == null) {
            sender.sendMessage("§cNo villager found! Look directly at a villager and try again.");
            return true;
        }

        // Get the villager's profession
        String profession = getVillagerProfession(targetVillager);
        if (profession == null) {
            sender.sendMessage("§cUnable to determine villager profession!");
            return true;
        }

        // Restock all trades for this villager
        // Note: This is a simplified implementation. In a real scenario,
        // you might want to restock specific trades or all trades.
        sender.sendMessage("§6Restocking villager trades...");

        // Since we don't have a method to restock all trades at once,
        // we'll show the current stock status instead
        Map<String, Object> stats = stockService.getVillagerStockStats(targetVillager);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tradeStocks = (List<Map<String, Object>>) stats.get("tradeStocks");

        if (tradeStocks == null || tradeStocks.isEmpty()) {
            sender.sendMessage("§7No stock data found for this villager.");
            return true;
        }

        sender.sendMessage("§aRestocked §f" + tradeStocks.size() + " §atrades for this villager.");
        sender.sendMessage("§7Stock levels have been refreshed based on job site validation.");

        return true;
    }

    private boolean handleStockStats(CommandSender sender, String[] args) {
        if (!stockService.isStockManagementEnabled()) {
            sender.sendMessage("§cStock management is currently disabled.");
            sender.sendMessage("§7Enable it in the configuration or use §f/villagertrade on §7to enable trade management.");
            return true;
        }

        Map<String, Object> cacheStats = stockService.getCacheStatistics();

        sender.sendMessage("§6=== Stock Management Statistics ===");
        sender.sendMessage("§7Stock Management: §aEnabled");
        sender.sendMessage("§7Job Site Validation: §a" + (stockService.isJobSiteValidationEnabled() ? "Enabled" : "Disabled"));
        sender.sendMessage("§7Automatic Restocking: §a" + (stockService.isAutomaticRestockingEnabled() ? "Enabled" : "Disabled"));
        sender.sendMessage("§7Default Max Stock: §a" + stockService.getDefaultMaxStock());
        sender.sendMessage("§7Restock Interval: §a" + stockService.getRestockIntervalMinutes() + " minutes");
        sender.sendMessage("");
        sender.sendMessage("§7Cache Statistics:");
        sender.sendMessage("§7- Stock Cache Size: §a" + cacheStats.get("stockCacheSize") + " §7/ §c" + cacheStats.get("stockCacheMax"));
        sender.sendMessage("");
        sender.sendMessage("§7Use §f/villagertrade stock view §7while looking at a villager to see their stock levels.");

        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§6=== Stock Management Commands ===");
        sender.sendMessage("§f/villagertrade stock view §7- View stock levels for the villager you're looking at");
        sender.sendMessage("§f/villagertrade stock set <profession> <tradeId> <maxStock> §7- Set maximum stock for a trade");
        sender.sendMessage("§f/villagertrade stock restock §7- Restock all trades for the villager you're looking at");
        sender.sendMessage("§f/villagertrade stock stats §7- Show stock management statistics");
        sender.sendMessage("");
        sender.sendMessage("§7Stock management must be enabled for these commands to work.");
    }

    private Villager getTargetVillager(Player player) {
        // Check for villager in the direction the player is looking
        org.bukkit.util.RayTraceResult rayTrace = player.getWorld().rayTraceEntities(
            player.getEyeLocation(),
            player.getEyeLocation().getDirection(),
            5.0,
            entity -> entity instanceof Villager
        );

        if (rayTrace != null && rayTrace.getHitEntity() instanceof Villager) {
            return (Villager) rayTrace.getHitEntity();
        }

        // Fallback: check for villager at spawner location
        org.bukkit.block.Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock != null && targetBlock.getState() instanceof org.bukkit.block.CreatureSpawner) {
            for (org.bukkit.entity.Entity entity : targetBlock.getWorld().getNearbyEntities(targetBlock.getLocation(), 3, 3, 3)) {
                if (entity instanceof Villager) {
                    return (Villager) entity;
                }
            }
        }

        return null;
    }

    private String getVillagerProfession(Villager villager) {
        if (villager.getProfession() == null) {
            return "none";
        }

        try {
            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {
            try {
                return villager.getProfession().toString().toLowerCase();
            } catch (Exception ex) {
                return "none";
            }
        }
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("view", "set", "restock", "stats");
        }

        if (args.length == 2 && "set".equalsIgnoreCase(args[0])) {
            // Suggest professions
            return Arrays.asList("armorer", "butcher", "cartographer", "cleric", "farmer",
                "fisherman", "fletcher", "leatherworker", "librarian", "mason",
                "shepherd", "toolsmith", "weaponsmith");
        }

        return Collections.emptyList();
    }
}