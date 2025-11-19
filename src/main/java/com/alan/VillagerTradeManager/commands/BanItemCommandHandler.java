package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.services.SettingsService;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BanItemCommandHandler implements CommandHandler {

    private final SettingsService settingsService;

    public BanItemCommandHandler(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0)
            return false;

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "banitem":
                return handleBanItem(sender, args);
            case "unbanitem":
                return handleUnbanItem(sender, args);
            case "listbanneditems":
                return handleListBannedItems(sender, args);
            default:
                return false;
        }
    }

    private boolean handleBanItem(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade banitem <item_type>");
            sender.sendMessage("§7Example: /vtrade banitem diamond_helmet");
            sender.sendMessage(
                    "§7This will disable ALL trades that result in diamond helmets (including enchanted ones).");
            return true;
        }

        String itemType = args[1].toUpperCase();

        try {
            Material.valueOf(itemType);
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cInvalid item type! §f" + itemType + " §cis not a valid Minecraft item.");
            sender.sendMessage("§7Use item names like: DIAMOND_HELMET, ENCHANTED_GOLDEN_APPLE, etc.");
            return true;
        }

        if (settingsService.isItemBanned(itemType)) {
            sender.sendMessage("§cItem §f" + itemType.toLowerCase() + " §cis already banned!");
            return true;
        }

        String bannedBy = sender.getName();
        settingsService.banItem(itemType, bannedBy);

        sender.sendMessage("§aSuccessfully banned item §f" + itemType.toLowerCase() + "§a from villager trades.");
        sender.sendMessage("§7All villagers will no longer offer trades for this item.");
        sender.sendMessage("§7Banned by: §f" + bannedBy);

        return true;
    }

    private boolean handleUnbanItem(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade unbanitem <item_type>");
            sender.sendMessage("§7Use §f/vtrade listbanneditems §7to see banned items.");
            return true;
        }

        String itemType = args[1].toUpperCase();

        if (!settingsService.isItemBanned(itemType)) {
            sender.sendMessage("§cItem §f" + itemType.toLowerCase() + " §cis not currently banned!");
            return true;
        }

        settingsService.unbanItem(itemType);

        sender.sendMessage("§aSuccessfully unbanned item §f" + itemType.toLowerCase() + "§a.");
        sender.sendMessage("§7Villagers can now offer trades for this item again.");
        sender.sendMessage("§7Unbanned by: §f" + sender.getName());

        return true;
    }

    private boolean handleListBannedItems(CommandSender sender, String[] args) {
        List<String> bannedItems = settingsService.getAllBannedItems();

        if (bannedItems.isEmpty()) {
            sender.sendMessage("§6=== Banned Items ===");
            sender.sendMessage("§7No items are currently banned from villager trades.");
            return true;
        }

        sender.sendMessage("§6=== Banned Items ===");
        sender.sendMessage("§7These items cannot be obtained through villager trades:");

        for (String itemType : bannedItems) {
            sender.sendMessage("  §7- §c" + itemType.toLowerCase());
        }

        sender.sendMessage("");
        sender.sendMessage("§7Use §f/vtrade unbanitem <item> §7to allow trades for an item again.");
        sender.sendMessage("§7Total banned items: §c" + bannedItems.size());

        return true;
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 2 && (args[0].equalsIgnoreCase("banitem") || args[0].equalsIgnoreCase("unbanitem"))) {
            List<String> itemCompletions = Arrays.stream(Material.values())
                    .map(material -> material.name().toLowerCase())
                    .collect(Collectors.toList());
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[1], itemCompletions, matches);
            Collections.sort(matches);
            return matches;
        }
        return Collections.emptyList();
    }
}
