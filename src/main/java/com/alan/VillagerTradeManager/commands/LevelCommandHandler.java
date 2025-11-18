package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.services.VillagerLevelService;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handles villager level progression commands.
 */
public class LevelCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final VillagerLevelService villagerLevelService;

    public LevelCommandHandler(VillagerTradeManager plugin, VillagerLevelService villagerLevelService) {
        this.plugin = plugin;
        this.villagerLevelService = villagerLevelService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sendUsage(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "info":
                return handleInfo(sender, args);
            case "set":
                return handleSetLevel(sender, args);
            case "addxp":
                return handleAddXp(sender, args);
            case "reset":
                return handleReset(sender, args);
            case "stats":
                return handleStats(sender, args);
            default:
                sendUsage(sender);
                return true;
        }
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "villagertrade.level.info")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to view villager level info.");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;
        Villager targetVillager = findTargetVillager(player);

        if (targetVillager == null) {
            sender.sendMessage(ChatColor.RED + "No villager found. Look at a villager and use this command.");
            return true;
        }

        try {
            VillagerLevelService.VillagerProgression progression = villagerLevelService.getVillagerProgression(targetVillager);

            sender.sendMessage(ChatColor.GOLD + "=== Villager Level Info ===");
            sender.sendMessage(ChatColor.YELLOW + "UUID: " + ChatColor.WHITE + targetVillager.getUniqueId());
            sender.sendMessage(ChatColor.YELLOW + "Profession: " + ChatColor.WHITE + progression.getProfession());
            sender.sendMessage(ChatColor.YELLOW + "Level: " + ChatColor.WHITE + progression.getCurrentLevel() + "/5");
            sender.sendMessage(ChatColor.YELLOW + "XP: " + ChatColor.WHITE + progression.getCurrentXp() + "/" + progression.getTotalXpForNextLevel());
            sender.sendMessage(ChatColor.YELLOW + "XP to next level: " + ChatColor.WHITE + progression.getXpForNextLevel());
            sender.sendMessage(ChatColor.YELLOW + "Total XP earned: " + ChatColor.WHITE + progression.getTotalXpEarned());

            if (progression.getCurrentLevel() < 5) {
                sender.sendMessage(ChatColor.GREEN + "Next level unlocks: " + getNextLevelUnlocks(progression.getCurrentLevel() + 1));
            } else {
                sender.sendMessage(ChatColor.GOLD + "Max level reached!");
            }

        } catch (DatabaseException e) {
            sender.sendMessage(ChatColor.RED + "Failed to load villager progression: " + e.getMessage());
            plugin.getLogger().warning("Failed to get villager progression for info command: " + e.getMessage());
        }

        return true;
    }

    private boolean handleSetLevel(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "villagertrade.level.set")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to set villager levels.");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /villagertrade level set <level> [villager_uuid]");
            return true;
        }

        int level;
        try {
            level = Integer.parseInt(args[1]);
            if (level < 1 || level > 5) {
                sender.sendMessage(ChatColor.RED + "Level must be between 1 and 5.");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid level number.");
            return true;
        }

        Villager targetVillager = null;

        if (args.length >= 3) {
            // UUID specified
            try {
                UUID villagerId = UUID.fromString(args[2]);
                targetVillager = findVillagerByUUID(villagerId);
                if (targetVillager == null) {
                    sender.sendMessage(ChatColor.RED + "Villager with UUID " + villagerId + " not found.");
                    return true;
                }
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Invalid UUID format.");
                return true;
            }
        } else if (sender instanceof Player) {
            // Find villager player is looking at
            Player player = (Player) sender;
            targetVillager = findTargetVillager(player);
            if (targetVillager == null) {
                sender.sendMessage(ChatColor.RED + "No villager found. Look at a villager and use this command.");
                return true;
            }
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify a villager UUID.");
            return true;
        }

        try {
            villagerLevelService.setVillagerLevel(targetVillager, level);
            sender.sendMessage(ChatColor.GREEN + "Set villager level to " + level + ".");
            plugin.getLogger().info(sender.getName() + " set villager " + targetVillager.getUniqueId() + " level to " + level);
        } catch (DatabaseException e) {
            sender.sendMessage(ChatColor.RED + "Failed to set villager level: " + e.getMessage());
            plugin.getLogger().warning("Failed to set villager level: " + e.getMessage());
        }

        return true;
    }

    private boolean handleAddXp(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "villagertrade.level.addxp")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to add villager XP.");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /villagertrade level addxp <amount> [villager_uuid]");
            return true;
        }

        int xpAmount;
        try {
            xpAmount = Integer.parseInt(args[1]);
            if (xpAmount <= 0) {
                sender.sendMessage(ChatColor.RED + "XP amount must be positive.");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid XP amount.");
            return true;
        }

        Villager targetVillager = null;

        if (args.length >= 3) {
            // UUID specified
            try {
                UUID villagerId = UUID.fromString(args[2]);
                targetVillager = findVillagerByUUID(villagerId);
                if (targetVillager == null) {
                    sender.sendMessage(ChatColor.RED + "Villager with UUID " + villagerId + " not found.");
                    return true;
                }
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Invalid UUID format.");
                return true;
            }
        } else if (sender instanceof Player) {
            // Find villager player is looking at
            Player player = (Player) sender;
            targetVillager = findTargetVillager(player);
            if (targetVillager == null) {
                sender.sendMessage(ChatColor.RED + "No villager found. Look at a villager and use this command.");
                return true;
            }
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify a villager UUID.");
            return true;
        }

        try {
            villagerLevelService.addVillagerXp(targetVillager, xpAmount);
            sender.sendMessage(ChatColor.GREEN + "Added " + xpAmount + " XP to villager.");
            plugin.getLogger().info(sender.getName() + " added " + xpAmount + " XP to villager " + targetVillager.getUniqueId());
        } catch (DatabaseException e) {
            sender.sendMessage(ChatColor.RED + "Failed to add XP to villager: " + e.getMessage());
            plugin.getLogger().warning("Failed to add XP to villager: " + e.getMessage());
        }

        return true;
    }

    private boolean handleReset(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "villagertrade.level.reset")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to reset villager progression.");
            return true;
        }

        Villager targetVillager = null;

        if (args.length >= 2) {
            // UUID specified
            try {
                UUID villagerId = UUID.fromString(args[1]);
                targetVillager = findVillagerByUUID(villagerId);
                if (targetVillager == null) {
                    sender.sendMessage(ChatColor.RED + "Villager with UUID " + villagerId + " not found.");
                    return true;
                }
            } catch (IllegalArgumentException e) {
                sender.sendMessage(ChatColor.RED + "Invalid UUID format.");
                return true;
            }
        } else if (sender instanceof Player) {
            // Find villager player is looking at
            Player player = (Player) sender;
            targetVillager = findTargetVillager(player);
            if (targetVillager == null) {
                sender.sendMessage(ChatColor.RED + "No villager found. Look at a villager and use this command.");
                return true;
            }
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify a villager UUID.");
            return true;
        }

        try {
            villagerLevelService.resetVillagerProgression(targetVillager);
            sender.sendMessage(ChatColor.GREEN + "Reset villager progression to level 1.");
            plugin.getLogger().info(sender.getName() + " reset villager " + targetVillager.getUniqueId() + " progression");
        } catch (DatabaseException e) {
            sender.sendMessage(ChatColor.RED + "Failed to reset villager progression: " + e.getMessage());
            plugin.getLogger().warning("Failed to reset villager progression: " + e.getMessage());
        }

        return true;
    }

    private boolean handleStats(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "villagertrade.level.stats")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to view level statistics.");
            return true;
        }

        // Show level progression statistics
        sender.sendMessage(ChatColor.GOLD + "=== Level Progression Stats ===");
        sender.sendMessage(ChatColor.YELLOW + "XP Requirements per Level:");
        int[] requirements = villagerLevelService.getLevelXpRequirements();
        for (int i = 1; i < requirements.length; i++) {
            sender.sendMessage(ChatColor.WHITE + "  Level " + i + ": " + requirements[i] + " XP");
        }

        sender.sendMessage(ChatColor.YELLOW + "XP Rewards per Trade Tier:");
        for (int tier = 1; tier <= 5; tier++) {
            int reward = villagerLevelService.getXpRewardForTradeTier(tier);
            sender.sendMessage(ChatColor.WHITE + "  Tier " + tier + ": " + reward + " XP");
        }

        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== Villager Level Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/vt level info " + ChatColor.WHITE + "- View villager level info");
        sender.sendMessage(ChatColor.YELLOW + "/vt level set <level> [uuid] " + ChatColor.WHITE + "- Set villager level (1-5)");
        sender.sendMessage(ChatColor.YELLOW + "/vt level addxp <amount> [uuid] " + ChatColor.WHITE + "- Add XP to villager");
        sender.sendMessage(ChatColor.YELLOW + "/vt level reset [uuid] " + ChatColor.WHITE + "- Reset villager progression");
        sender.sendMessage(ChatColor.YELLOW + "/vt level stats " + ChatColor.WHITE + "- View level progression stats");
    }

    private Villager findTargetVillager(Player player) {
        // Find the villager the player is looking at
        for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
            if (entity instanceof Villager) {
                // Check if player is looking at this villager (simple distance check)
                if (entity.getLocation().distance(player.getLocation()) <= 3) {
                    return (Villager) entity;
                }
            }
        }
        return null;
    }

    private Villager findVillagerByUUID(UUID uuid) {
        // Search all worlds for the villager
        for (org.bukkit.World world : plugin.getServer().getWorlds()) {
            for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
                for (org.bukkit.entity.Entity entity : chunk.getEntities()) {
                    if (entity instanceof Villager && entity.getUniqueId().equals(uuid)) {
                        return (Villager) entity;
                    }
                }
            }
        }
        return null;
    }

    private String getNextLevelUnlocks(int nextLevel) {
        switch (nextLevel) {
            case 2: return "Apprentice trades";
            case 3: return "Journeyman trades";
            case 4: return "Expert trades";
            case 5: return "Master trades";
            default: return "Unknown";
        }
    }

    private boolean hasPermission(CommandSender sender, String permission) {
        return sender.hasPermission(permission) || sender.isOp();
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("info");
            completions.add("set");
            completions.add("addxp");
            completions.add("reset");
            completions.add("stats");
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            switch (subCommand) {
                case "set":
                    for (int i = 1; i <= 5; i++) {
                        completions.add(String.valueOf(i));
                    }
                    break;
                case "addxp":
                    completions.add("10");
                    completions.add("50");
                    completions.add("100");
                    completions.add("500");
                    break;
            }
        }

        return completions;
    }
}