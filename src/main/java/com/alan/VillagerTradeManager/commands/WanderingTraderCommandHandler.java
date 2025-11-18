package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.WanderingTraderService;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Command handler for wandering trader management commands.
 */
public class WanderingTraderCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final WanderingTraderService wanderingTraderService;

    public WanderingTraderCommandHandler(VillagerTradeManager plugin, WanderingTraderService wanderingTraderService) {
        this.plugin = plugin;
        this.wanderingTraderService = wanderingTraderService;
    }

    private boolean checkPermission(CommandSender sender, String permission) {
        if (!(sender instanceof Player)) return true; // Console always has permission
        Player player = (Player) sender;
        return player.hasPermission(permission);
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "list":
                return handleListCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "info":
                return handleInfoCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "trades":
                return handleTradesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "llamas":
                return handleLlamasCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "special":
                return handleSpecialCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "nearby":
                return handleNearbyCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean handleListCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.list")) return true;

        Collection<WanderingTraderService.WanderingTraderData> traders = wanderingTraderService.getActiveTraders();

        if (traders.isEmpty()) {
            sender.sendMessage("§6=== Active Wandering Traders ===");
            sender.sendMessage("§7No active wandering traders found.");
            return true;
        }

        sender.sendMessage("§6=== Active Wandering Traders (" + traders.size() + ") ===");

        for (WanderingTraderService.WanderingTraderData data : traders) {
            long minutesLeft = data.getTimeUntilDespawn() / (60 * 1000);
            String status = minutesLeft <= 5 ? "§c" : minutesLeft <= 15 ? "§e" : "§a";

            sender.sendMessage(String.format("§7- §f%s §7at §a%.0f, %.0f, %.0f §7in §b%s §7| %s%d minutes left",
                data.getTraderId().toString().substring(0, 8),
                data.getSpawnLocation().getX(),
                data.getSpawnLocation().getY(),
                data.getSpawnLocation().getZ(),
                data.getSpawnLocation().getWorld().getName(),
                status,
                minutesLeft));
        }

        return true;
    }

    private boolean handleInfoCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.info")) return true;

        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        // Find nearest trader
        WanderingTraderService.WanderingTraderData nearest = wanderingTraderService.findNearestTrader(
            player.getLocation(), 64.0);

        if (nearest == null) {
            sender.sendMessage("§cNo wandering traders found within 64 blocks!");
            return true;
        }

        sender.sendMessage("§6=== Wandering Trader Info ===");
        sender.sendMessage("§7Location: §a" +
            String.format("%.1f, %.1f, %.1f", nearest.getSpawnLocation().getX(),
                nearest.getSpawnLocation().getY(), nearest.getSpawnLocation().getZ()) +
            " §7in §b" + nearest.getSpawnLocation().getWorld().getName());
        sender.sendMessage("§7Spawned: §a" + formatTimeAgo(System.currentTimeMillis() - nearest.getSpawnTime()) + " ago");
        sender.sendMessage("§7Despawns: §a" + formatTimeLeft(nearest.getTimeUntilDespawn()) + " from now");
        sender.sendMessage("§7Distance: §a" + String.format("%.1f blocks", player.getLocation().distance(nearest.getSpawnLocation())));
        sender.sendMessage("§7Special Trades: §a" + nearest.getAvailableTrades().size());

        // Show llama companions if enabled
        if (wanderingTraderService.isTrackLlamaCompanions()) {
            Set<UUID> llamas = wanderingTraderService.getLlamaCompanions(nearest.getTraderId());
            sender.sendMessage("§7Llama Companions: §a" + llamas.size());
        }

        return true;
    }

    private boolean handleTradesCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.trades")) return true;

        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        // Find nearest trader
        WanderingTraderService.WanderingTraderData nearest = wanderingTraderService.findNearestTrader(
            player.getLocation(), 64.0);

        if (nearest == null) {
            sender.sendMessage("§cNo wandering traders found within 64 blocks!");
            return true;
        }

        sender.sendMessage("§6=== Special Trades ===");

        if (nearest.getAvailableTrades().isEmpty()) {
            sender.sendMessage("§7This wandering trader has no special trades.");
            return true;
        }

        for (String tradeId : nearest.getAvailableTrades()) {
            WanderingTraderService.WanderingTraderTrade trade = wanderingTraderService.getSpecialTrade(tradeId);
            if (trade != null) {
                String rarityColor = getRarityColor(trade.getRarity());
                sender.sendMessage(String.format("§7- %s%s §7(Rarity: %s%d§7)",
                    rarityColor, formatTradeName(trade), rarityColor, trade.getRarity()));
            }
        }

        sender.sendMessage("");
        sender.sendMessage("§7Use §f/villagertrade wanderingtrader special §7to see all available special trades.");

        return true;
    }

    private boolean handleLlamasCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.llamas")) return true;
        if (!wanderingTraderService.isTrackLlamaCompanions()) {
            sender.sendMessage("§cLlama companion tracking is disabled!");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        // Find nearest trader
        WanderingTraderService.WanderingTraderData nearest = wanderingTraderService.findNearestTrader(
            player.getLocation(), 64.0);

        if (nearest == null) {
            sender.sendMessage("§cNo wandering traders found within 64 blocks!");
            return true;
        }

        Set<UUID> llamas = wanderingTraderService.getLlamaCompanions(nearest.getTraderId());

        sender.sendMessage("§6=== Llama Companions ===");
        sender.sendMessage("§7Trader: §f" + nearest.getTraderId().toString().substring(0, 8) + "...");

        if (llamas.isEmpty()) {
            sender.sendMessage("§7No llama companions found.");
        } else {
            sender.sendMessage("§7Companions: §a" + llamas.size());
            for (UUID llamaId : llamas) {
                sender.sendMessage("§7- §f" + llamaId.toString().substring(0, 8) + "...");
            }
        }

        return true;
    }

    private boolean handleSpecialCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.special")) return true;

        Collection<WanderingTraderService.WanderingTraderTrade> specialTrades = wanderingTraderService.getAllSpecialTrades();

        if (specialTrades.isEmpty()) {
            sender.sendMessage("§6=== Special Trades ===");
            sender.sendMessage("§7No special trades configured.");
            return true;
        }

        sender.sendMessage("§6=== Special Trades (" + specialTrades.size() + ") ===");

        // Group by rarity
        Map<Integer, List<WanderingTraderService.WanderingTraderTrade>> byRarity = specialTrades.stream()
            .collect(Collectors.groupingBy(WanderingTraderService.WanderingTraderTrade::getRarity));

        for (int rarity = 5; rarity >= 1; rarity--) {
            List<WanderingTraderService.WanderingTraderTrade> trades = byRarity.get(rarity);
            if (trades != null && !trades.isEmpty()) {
                String rarityName = getRarityName(rarity);
                String rarityColor = getRarityColor(rarity);
                sender.sendMessage(String.format("%s--- %s (Rarity %d) ---", rarityColor, rarityName, rarity));

                for (WanderingTraderService.WanderingTraderTrade trade : trades) {
                    sender.sendMessage(String.format("§7- §f%s", formatTradeName(trade)));
                }
                sender.sendMessage("");
            }
        }

        return true;
    }

    private boolean handleNearbyCommand(CommandSender sender, String[] args) {
        if (!checkPermission(sender, "villagertrade.wanderingtrader.nearby")) return true;

        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;
        double radius = 128.0; // Default radius

        if (args.length > 0) {
            try {
                radius = Double.parseDouble(args[0]);
                if (radius <= 0 || radius > 1000) {
                    sender.sendMessage("§cRadius must be between 1 and 1000 blocks!");
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid radius! Use a number between 1 and 1000.");
                return true;
            }
        }

        WanderingTraderService.WanderingTraderData nearest = wanderingTraderService.findNearestTrader(
            player.getLocation(), radius);

        if (nearest == null) {
            sender.sendMessage("§cNo wandering traders found within " + (int)radius + " blocks!");
            return true;
        }

        double distance = player.getLocation().distance(nearest.getSpawnLocation());
        long minutesLeft = nearest.getTimeUntilDespawn() / (60 * 1000);

        sender.sendMessage("§6=== Nearest Wandering Trader ===");
        sender.sendMessage("§7Distance: §a" + String.format("%.1f blocks", distance));
        sender.sendMessage("§7Direction: §a" + getDirection(player.getLocation(), nearest.getSpawnLocation()));
        sender.sendMessage("§7Time Left: §a" + formatTimeLeft(nearest.getTimeUntilDespawn()));
        sender.sendMessage("§7Special Trades: §a" + nearest.getAvailableTrades().size());

        if (wanderingTraderService.isTrackLlamaCompanions()) {
            Set<UUID> llamas = wanderingTraderService.getLlamaCompanions(nearest.getTraderId());
            sender.sendMessage("§7Llamas: §a" + llamas.size());
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6=== Wandering Trader Commands ===");
        sender.sendMessage("§f/villagertrade wanderingtrader list §7- List all active wandering traders");
        sender.sendMessage("§f/villagertrade wanderingtrader info §7- Show info about nearest trader");
        sender.sendMessage("§f/villagertrade wanderingtrader trades §7- Show special trades of nearest trader");
        sender.sendMessage("§f/villagertrade wanderingtrader llamas §7- Show llama companions of nearest trader");
        sender.sendMessage("§f/villagertrade wanderingtrader special §7- List all available special trades");
        sender.sendMessage("§f/villagertrade wanderingtrader nearby [radius] §7- Find nearest trader within radius");
    }

    private String formatTimeAgo(long millis) {
        long minutes = millis / (60 * 1000);
        if (minutes < 60) {
            return minutes + " minutes";
        }
        long hours = minutes / 60;
        return hours + " hours";
    }

    private String formatTimeLeft(long millis) {
        long minutes = millis / (60 * 1000);
        if (minutes < 60) {
            return minutes + " minutes";
        }
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        return hours + "h " + remainingMinutes + "m";
    }

    private String getDirection(org.bukkit.Location from, org.bukkit.Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();

        double angle = Math.toDegrees(Math.atan2(dz, dx));
        angle = (angle + 360) % 360;

        if (angle >= 337.5 || angle < 22.5) return "South";
        if (angle >= 22.5 && angle < 67.5) return "Southwest";
        if (angle >= 67.5 && angle < 112.5) return "West";
        if (angle >= 112.5 && angle < 157.5) return "Northwest";
        if (angle >= 157.5 && angle < 202.5) return "North";
        if (angle >= 202.5 && angle < 247.5) return "Northeast";
        if (angle >= 247.5 && angle < 292.5) return "East";
        return "Southeast";
    }

    private String getRarityColor(int rarity) {
        switch (rarity) {
            case 5: return "§4"; // Dark red - Legendary
            case 4: return "§5"; // Purple - Epic
            case 3: return "§9"; // Blue - Rare
            case 2: return "§a"; // Green - Uncommon
            case 1: return "§7"; // Gray - Common
            default: return "§f"; // White
        }
    }

    private String getRarityName(int rarity) {
        switch (rarity) {
            case 5: return "Legendary";
            case 4: return "Epic";
            case 3: return "Rare";
            case 2: return "Uncommon";
            case 1: return "Common";
            default: return "Unknown";
        }
    }

    private String formatTradeName(WanderingTraderService.WanderingTraderTrade trade) {
        ItemStack result = trade.getResult();
        List<ItemStack> ingredients = trade.getIngredients();

        StringBuilder sb = new StringBuilder();
        sb.append(result.getAmount()).append(" ").append(result.getType().name().toLowerCase().replace("_", " "));

        sb.append(" for ");
        for (int i = 0; i < ingredients.size(); i++) {
            if (i > 0) sb.append(" + ");
            ItemStack ingredient = ingredients.get(i);
            sb.append(ingredient.getAmount()).append(" ").append(ingredient.getType().name().toLowerCase().replace("_", " "));
        }

        return sb.toString();
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Arrays.asList("list", "info", "trades", "llamas", "special", "nearby");
        }

        if (args.length == 2 && "nearby".equals(args[0])) {
            return Arrays.asList("32", "64", "128", "256");
        }

        return Collections.emptyList();
    }
}