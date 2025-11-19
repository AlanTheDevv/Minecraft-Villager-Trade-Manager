package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.TradeEnhancementService;
import com.alan.VillagerTradeManager.services.TradeEnhancementService.TradePrerequisite;
import com.alan.VillagerTradeManager.services.TradeEnhancementService.TradeChain;
import com.alan.VillagerTradeManager.services.TradeEnhancementService.PrerequisiteType;
import com.alan.VillagerTradeManager.validation.InputValidator;
import com.alan.VillagerTradeManager.validation.ValidationResult;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Command handler for trade enhancement features including prerequisites and trade chains.
 *
 * @author Kilo Code
 * @version 1.0.0
 * @since 11.6.0
 */
public class TradeEnhancementCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeEnhancementService enhancementService;

    public TradeEnhancementCommandHandler(VillagerTradeManager plugin, TradeEnhancementService enhancementService) {
        this.plugin = plugin;
        this.enhancementService = enhancementService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0) return false;

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "addprerequisite":
                return handleAddPrerequisiteCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "removeprerequisite":
                return handleRemovePrerequisiteCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "listprerequisites":
                return handleListPrerequisitesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "addchain":
                return handleAddChainCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "removechain":
                return handleRemoveChainCommand(sender, Arrays.copyOfRange(args, 1, args.length));
            case "listchains":
                return handleListChainsCommand(sender);
            case "enhancementstats":
                return handleEnhancementStatsCommand(sender);
            default:
                return false;
        }
    }

    @Override
    public java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> completions = Arrays.asList("addprerequisite", "removeprerequisite", "listprerequisites",
                    "addchain", "removechain", "listchains", "enhancementstats");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[0], completions, matches);
            Collections.sort(matches);
            return matches;
        } else if (args.length >= 2) {
            String subCommand = args[0].toLowerCase();
            switch (subCommand) {
                case "addprerequisite":
                    return getAddPrerequisiteCompletions(args);
                case "removeprerequisite":
                    return getRemovePrerequisiteCompletions(args);
                case "listprerequisites":
                    return getListPrerequisitesCompletions(args);
                case "addchain":
                case "removechain":
                    return getChainCompletions(args);
            }
        }
        return null;
    }

    private boolean handleAddPrerequisiteCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.enhancement.prerequisites")) {
            sender.sendMessage("§cYou don't have permission to manage trade prerequisites!");
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage("§cUsage: /vtrade addprerequisite <tradeId> <type> <value> [description]");
            sender.sendMessage("§7Available types: " + Arrays.toString(PrerequisiteType.values()));
            return true;
        }

        String tradeId = args[0];
        String typeStr = args[1].toLowerCase();
        String value = args[2];
        String description = args.length > 3 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : "Custom prerequisite";

        // Validate prerequisite type
        PrerequisiteType type;
        try {
            type = PrerequisiteType.valueOf(typeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cInvalid prerequisite type: " + typeStr);
            sender.sendMessage("§7Available types: " + Arrays.toString(PrerequisiteType.values()));
            return true;
        }

        try {
            enhancementService.addTradePrerequisite(tradeId, type, value, description);
            sender.sendMessage("§aAdded prerequisite §7" + type + "§a for trade §f" + tradeId);
            sender.sendMessage("§7Value: §e" + value + " §7| Description: §f" + description);
        } catch (Exception e) {
            sender.sendMessage("§cFailed to add prerequisite: " + e.getMessage());
            plugin.getLogger().warning("Failed to add prerequisite for trade " + tradeId + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleRemovePrerequisiteCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.enhancement.prerequisites")) {
            sender.sendMessage("§cYou don't have permission to manage trade prerequisites!");
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage("§cUsage: /vtrade removeprerequisite <prerequisiteId>");
            return true;
        }

        String prerequisiteId = args[0];

        try {
            enhancementService.removeTradePrerequisite(prerequisiteId);
            sender.sendMessage("§aRemoved prerequisite §7" + prerequisiteId);
        } catch (Exception e) {
            sender.sendMessage("§cFailed to remove prerequisite: " + e.getMessage());
            plugin.getLogger().warning("Failed to remove prerequisite " + prerequisiteId + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleListPrerequisitesCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.enhancement.prerequisites")) {
            sender.sendMessage("§cYou don't have permission to view trade prerequisites!");
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage("§cUsage: /vtrade listprerequisites <tradeId>");
            return true;
        }

        String tradeId = args[0];

        try {
            List<TradePrerequisite> prerequisites = enhancementService.getTradePrerequisites(tradeId);

            if (prerequisites.isEmpty()) {
                sender.sendMessage("§7No prerequisites found for trade §f" + tradeId);
                return true;
            }

            sender.sendMessage("§6Prerequisites for trade §f" + tradeId + "§6:");
            for (TradePrerequisite prereq : prerequisites) {
                sender.sendMessage("§7• §e" + prereq.getPrerequisiteId() + " §7(" + prereq.getType() + ")");
                sender.sendMessage("  §7Value: §f" + prereq.getRequiredValue());
                sender.sendMessage("  §7Description: §f" + prereq.getDescription());
            }

        } catch (Exception e) {
            sender.sendMessage("§cFailed to list prerequisites: " + e.getMessage());
            plugin.getLogger().warning("Failed to list prerequisites for trade " + tradeId + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleAddChainCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.enhancement.chains")) {
            sender.sendMessage("§cYou don't have permission to manage trade chains!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade addchain <parentTrade> <childTrade> [completions]");
            return true;
        }

        String parentTrade = args[0];
        String childTrade = args[1];
        int completions = 1;

        if (args.length > 2) {
            try {
                completions = Integer.parseInt(args[2]);
                if (completions < 1) {
                    sender.sendMessage("§cCompletions must be at least 1!");
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid completions value: " + args[2]);
                return true;
            }
        }

        try {
            enhancementService.createTradeChain(parentTrade, childTrade, completions);
            sender.sendMessage("§aCreated trade chain: §7" + parentTrade + " §f→ §7" + childTrade);
            sender.sendMessage("§7Required completions: §e" + completions);
        } catch (Exception e) {
            sender.sendMessage("§cFailed to create trade chain: " + e.getMessage());
            plugin.getLogger().warning("Failed to create trade chain " + parentTrade + " -> " + childTrade + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleRemoveChainCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("villagertrade.enhancement.chains")) {
            sender.sendMessage("§cYou don't have permission to manage trade chains!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade removechain <parentTrade> <childTrade>");
            return true;
        }

        String parentTrade = args[0];
        String childTrade = args[1];
        String chainId = parentTrade + "_to_" + childTrade + "_" + System.currentTimeMillis();

        // Find the actual chain ID
        try {
            List<TradeChain> chains = enhancementService.getAllTradeChains();
            for (TradeChain chain : chains) {
                if (chain.getParentTradeId().equals(parentTrade) && chain.getChildTradeId().equals(childTrade)) {
                    chainId = chain.getChainId();
                    break;
                }
            }

            enhancementService.removeTradeChain(chainId);
            sender.sendMessage("§aRemoved trade chain: §7" + parentTrade + " §f→ §7" + childTrade);
        } catch (Exception e) {
            sender.sendMessage("§cFailed to remove trade chain: " + e.getMessage());
            plugin.getLogger().warning("Failed to remove trade chain " + parentTrade + " -> " + childTrade + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleListChainsCommand(CommandSender sender) {
        if (!sender.hasPermission("villagertrade.enhancement.chains")) {
            sender.sendMessage("§cYou don't have permission to view trade chains!");
            return true;
        }

        try {
            List<TradeChain> chains = enhancementService.getAllTradeChains();

            if (chains.isEmpty()) {
                sender.sendMessage("§7No trade chains configured.");
                return true;
            }

            sender.sendMessage("§6Trade Chains:");
            for (TradeChain chain : chains) {
                sender.sendMessage("§7• §e" + chain.getParentTradeId() + " §f→ §e" + chain.getChildTradeId());
                sender.sendMessage("  §7Order: §f" + chain.getUnlockOrder() + " §7| Completions: §f" + chain.getRequiredCompletions());
            }

        } catch (Exception e) {
            sender.sendMessage("§cFailed to list trade chains: " + e.getMessage());
            plugin.getLogger().warning("Failed to list trade chains: " + e.getMessage());
        }

        return true;
    }

    private boolean handleEnhancementStatsCommand(CommandSender sender) {
        if (!sender.hasPermission("villagertrade.enhancement.stats")) {
            sender.sendMessage("§cYou don't have permission to view enhancement statistics!");
            return true;
        }

        try {
            Map<String, Object> stats = enhancementService.getCacheStatistics();

            sender.sendMessage("§6=== Trade Enhancement Statistics ===");
            sender.sendMessage("§7Prerequisite Cache:");
            sender.sendMessage("  §7Size: §a" + stats.get("prerequisiteCacheSize") + " §7/ §c" + stats.get("prerequisiteCacheMax"));
            sender.sendMessage("  §7Hit Rate: §e" + String.format("%.1f%%", (Double) stats.get("prerequisiteCacheHitRate") * 100));

            sender.sendMessage("§7Trade Chain Cache:");
            sender.sendMessage("  §7Size: §a" + stats.get("tradeChainCacheSize") + " §7/ §c" + stats.get("tradeChainCacheMax"));
            sender.sendMessage("  §7Hit Rate: §e" + String.format("%.1f%%", (Double) stats.get("tradeChainCacheHitRate") * 100));

            sender.sendMessage("§7Player Discovery Cache:");
            sender.sendMessage("  §7Size: §a" + stats.get("playerDiscoveryCacheSize") + " §7/ §c" + stats.get("playerDiscoveryCacheMax"));
            sender.sendMessage("  §7Hit Rate: §e" + String.format("%.1f%%", (Double) stats.get("playerDiscoveryCacheHitRate") * 100));

            sender.sendMessage("§7Enhancement Status:");
            sender.sendMessage("  §7Enabled: " + (enhancementService.isEnhancementsEnabled() ? "§aYes" : "§cNo"));
            sender.sendMessage("  §7Prerequisites: " + (enhancementService.isEnhancementsEnabled() ? "§aEnabled" : "§cDisabled"));
            sender.sendMessage("  §7Chains: " + (enhancementService.isEnhancementsEnabled() ? "§aEnabled" : "§cDisabled"));

        } catch (Exception e) {
            sender.sendMessage("§cFailed to retrieve enhancement statistics: " + e.getMessage());
            plugin.getLogger().warning("Failed to get enhancement statistics: " + e.getMessage());
        }

        return true;
    }

    private List<String> getAddPrerequisiteCompletions(String[] args) {
        if (args.length == 2) {
            // Trade ID completion - could be complex, return empty for now
            return Collections.emptyList();
        } else if (args.length == 3) {
            // Prerequisite type completion
            List<String> types = Arrays.stream(PrerequisiteType.values())
                    .map(type -> type.name().toLowerCase())
                    .collect(Collectors.toList());
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[2], types, matches);
            Collections.sort(matches);
            return matches;
        }
        return null;
    }

    private List<String> getRemovePrerequisiteCompletions(String[] args) {
        // Could implement prerequisite ID completion, but for now return empty
        return Collections.emptyList();
    }

    private List<String> getListPrerequisitesCompletions(String[] args) {
        // Trade ID completion
        return Collections.emptyList();
    }

    private List<String> getChainCompletions(String[] args) {
        // Trade ID completion for parent/child trades
        return Collections.emptyList();
    }
}