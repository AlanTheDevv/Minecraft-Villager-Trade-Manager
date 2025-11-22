package com.alan.VillagerTradeManager.commands;
import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.model.CustomTradeDefinition;
import com.alan.VillagerTradeManager.services.WanderingTraderService;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;
import java.util.*;
import java.util.stream.Collectors;
public class WanderingTraderCommandHandler implements CommandHandler {
    private final VillagerTradeManager plugin;
    private final WanderingTraderService wanderingTraderService;
    public WanderingTraderCommandHandler(VillagerTradeManager plugin, WanderingTraderService wanderingTraderService) {
        this.plugin = plugin;
        this.wanderingTraderService = wanderingTraderService;
    }
    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("wanderer")) {
            sendUsage(sender);
            return true;
        }
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        if (subArgs.length == 0) {
            sendUsage(sender);
            return true;
        }
        String subCommand = subArgs[0].toLowerCase();
        switch (subCommand) {
            case "add":
                return handleAdd(sender, Arrays.copyOfRange(subArgs, 1, subArgs.length));
            case "list":
                return handleList(sender);
            case "remove":
                return handleRemove(sender, Arrays.copyOfRange(subArgs, 1, subArgs.length));
            case "clear":
                return handleClear(sender);
            default:
                sendUsage(sender);
                return true;
        }
    }
    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 0) {
            return Collections.emptyList();
        }
        if (!args[0].equalsIgnoreCase("wanderer")) {
            return Collections.emptyList();
        }
        String prefix = args.length > 1 ? args[args.length - 1] : "";
        if (args.length == 1 || args.length == 2) {
            return getSubcommandCompletions(prefix);
        }
        String subCmd = args[1].toLowerCase();
        if (subCmd.equals("add")) {
            if (args.length == 3) {
                return getItemCompletions(prefix);
            } else if (args.length == 4) {
                return Arrays.asList("1", "5", "10", "16", "32", "64");
            } else if (args.length == 5) {
                return Arrays.asList("1", "5", "10", "15", "20", "25", "30", "35", "40", "45", "50", "64");
            }
        } else if (subCmd.equals("remove") && args.length == 3) {
            return getExistingItemCompletions(prefix);
        }
        return Collections.emptyList();
    }
    private boolean handleAdd(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /vtrade wanderer add <item> <quantity> <price>");
            sender.sendMessage("§7Example: /vtrade wanderer add diamond 5 32");
            return true;
        }
        String itemName = args[0];
        String quantityStr = args[1];
        String priceStr = args[2];
        Material material = Material.matchMaterial(itemName);
        if (material == null) {
            sender.sendMessage("§cInvalid item: " + itemName);
            sender.sendMessage("§7Use tab completion to see valid items");
            return true;
        }
        int quantity;
        try {
            quantity = Integer.parseInt(quantityStr);
            if (quantity <= 0 || quantity > 64) {
                sender.sendMessage("§cQuantity must be between 1 and 64");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid quantity: " + quantityStr);
            return true;
        }
        int price;
        try {
            price = Integer.parseInt(priceStr);
            if (price <= 0 || price > 64) {
                sender.sendMessage("§cPrice must be between 1 and 64 emeralds");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid price: " + priceStr);
            return true;
        }
        try {
            wanderingTraderService.addTrade(material.name(), quantity, price);
            sender.sendMessage("§aAdded wandering trader trade: §f" + quantity + "x " + material.name() + " §afor §e"
                    + price + " emeralds");
            sender.sendMessage("§7This trade will apply to all future wandering traders");
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to add trade: " + e.getMessage());
            plugin.getLogger().severe("Failed to add wandering trader trade: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§c" + e.getMessage());
        }
        return true;
    }
    private boolean handleList(CommandSender sender) {
        Collection<CustomTradeDefinition> trades = wanderingTraderService.getAllTrades();
        if (trades.isEmpty()) {
            sender.sendMessage("§7No custom wandering trader trades defined");
            sender.sendMessage("§7Use §f/vtrade wanderer add <item> <quantity> <price> §7to add a trade");
            return true;
        }
        sender.sendMessage("§6Wandering Trader Custom Trades §7(" + trades.size() + "):");
        for (CustomTradeDefinition trade : trades) {
            sender.sendMessage("  §a" + trade.getQuantity() + "x " + trade.getItemType() +
                    " §7for §e" + trade.getEmeraldCost() + " emeralds");
        }
        sender.sendMessage("");
        sender.sendMessage(
                "§7Replace vanilla trades: " + (wanderingTraderService.isReplaceVanillaTrades() ? "§aYes" : "§cNo"));
        sender.sendMessage("§7Max custom trades: §f" + wanderingTraderService.getMaxCustomTrades());
        return true;
    }
    private boolean handleRemove(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /vtrade wanderer remove <item>");
            sender.sendMessage("§7Example: /vtrade wanderer remove diamond");
            return true;
        }
        String itemName = args[0];
        Material material = Material.matchMaterial(itemName);
        if (material == null) {
            sender.sendMessage("§cInvalid item: " + itemName);
            return true;
        }
        try {
            boolean removed = wanderingTraderService.removeTrade(material.name());
            if (removed) {
                sender.sendMessage("§aRemoved all trades for: §f" + material.name());
            } else {
                sender.sendMessage("§7No trades found for: §f" + material.name());
            }
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to remove trade: " + e.getMessage());
            plugin.getLogger().severe("Failed to remove wandering trader trade: " + e.getMessage());
        }
        return true;
    }
    private boolean handleClear(CommandSender sender) {
        try {
            int count = wanderingTraderService.clearAllTrades();
            if (count > 0) {
                sender.sendMessage("§aCleared " + count + " wandering trader trade(s)");
            } else {
                sender.sendMessage("§7No trades to clear");
            }
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to clear trades: " + e.getMessage());
            plugin.getLogger().severe("Failed to clear wandering trader trades: " + e.getMessage());
        }
        return true;
    }
    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§6Wandering Trader Commands:");
        sender.sendMessage("  §e/vtrade wanderer add <item> <quantity> <price> §7- Add custom trade");
        sender.sendMessage("  §e/vtrade wanderer list §7- List all custom trades");
        sender.sendMessage("  §e/vtrade wanderer remove <item> §7- Remove trades for an item");
        sender.sendMessage("  §e/vtrade wanderer clear §7- Remove all custom trades");
        sender.sendMessage("");
        sender.sendMessage("§7Examples:");
        sender.sendMessage("  §f/vtrade wanderer add diamond 5 32");
        sender.sendMessage("  §f/vtrade wanderer add enchanted_book 1 45");
    }
    private List<String> getSubcommandCompletions(String prefix) {
        List<String> subcommands = Arrays.asList("add", "list", "remove", "clear");
        List<String> matches = new ArrayList<>();
        StringUtil.copyPartialMatches(prefix, subcommands, matches);
        Collections.sort(matches);
        return matches;
    }
    private List<String> getItemCompletions(String prefix) {
        List<String> materials = Arrays.stream(Material.values())
                .filter(Material::isItem)
                .map(m -> m.name().toLowerCase())
                .collect(Collectors.toList());
        List<String> matches = new ArrayList<>();
        StringUtil.copyPartialMatches(prefix, materials, matches);
        Collections.sort(matches);
        return matches.size() > 50 ? matches.subList(0, 50) : matches;
    }
    private List<String> getExistingItemCompletions(String prefix) {
        List<String> existingItems = wanderingTraderService.getAllTrades().stream()
                .map(t -> t.getItemType().toLowerCase())
                .distinct()
                .collect(Collectors.toList());
        List<String> matches = new ArrayList<>();
        StringUtil.copyPartialMatches(prefix, existingItems, matches);
        Collections.sort(matches);
        return matches;
    }
}
