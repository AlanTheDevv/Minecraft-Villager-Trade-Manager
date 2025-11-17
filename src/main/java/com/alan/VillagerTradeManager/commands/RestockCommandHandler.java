package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.validation.InputValidator;
import com.alan.VillagerTradeManager.validation.ValidationResult;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.*;


public class RestockCommandHandler implements CommandHandler {

    private final RestockService restockService;
    private final SettingsService settingsService;

    public RestockCommandHandler(RestockService restockService, SettingsService settingsService) {
        this.restockService = restockService;
        this.settingsService = settingsService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0) return false;

        String subCommand = args[0].toLowerCase();
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);

        switch (subCommand) {
            case "restock":
                return handleRestockCommand(sender, subArgs);
            case "restocktime":
                return handleRestockTimeCommand(sender, subArgs);
            case "restocklimit":
                return handleRestockLimitCommand(sender, subArgs);
            case "unlimitedrestock":
                return handleUnlimitedRestockCommand(sender, subArgs);
            case "instantrestock":
                return handleInstantRestockCommand(sender, subArgs);
            default:
                return false;
        }
    }

    @Override
    public java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> completions = Arrays.asList("restock", "restocktime", "restocklimit", "unlimitedrestock", "instantrestock");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[0], completions, matches);
            Collections.sort(matches);
            return matches;
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("restock") ||
                args[0].equalsIgnoreCase("unlimitedrestock") ||
                args[0].equalsIgnoreCase("instantrestock"))) {
            List<String> completions = Arrays.asList("on", "off", "status");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[1], completions, matches);
            Collections.sort(matches);
            return matches;
        }
        return null;
    }

    private boolean handleRestockCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /villagertrade restock <on|off>");
            return true;
        }

        if (args[0].equalsIgnoreCase("on")) {
            restockService.setCustomRestockEnabled(true);
            settingsService.saveSettingToDatabase("custom_restock_enabled", "true");
            sender.sendMessage("§aCustom villager restock system enabled!");
            return true;
        } else if (args[0].equalsIgnoreCase("off")) {
            restockService.setCustomRestockEnabled(false);
            settingsService.saveSettingToDatabase("custom_restock_enabled", "false");
            sender.sendMessage("§aCustom villager restock system disabled!");
            return true;
        } else {
            sender.sendMessage("§cUsage: /villagertrade restock <on|off>");
            return true;
        }
    }

    private boolean handleRestockTimeCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /villagertrade restocktime <minutes>");
            sender.sendMessage("§7Current restock time: §a" + restockService.getRestockIntervalMinutes() + " §7minutes");
            return true;
        }

        
        ValidationResult<Integer> minutesResult = InputValidator.validateRestockMinutes(args[0]);
        if (minutesResult.isInvalid()) {
            sender.sendMessage("§c" + minutesResult.getFirstError().orElse("Invalid restock time"));
            return true;
        }

        int minutes = minutesResult.getValue();
        restockService.setRestockIntervalMinutes(minutes);
        settingsService.saveSettingToDatabase("restock_interval_minutes", String.valueOf(minutes));
        sender.sendMessage("§aSet villager restock interval to §e" + minutes + " §aminutes.");
        return true;
    }

    private boolean handleRestockLimitCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /villagertrade restocklimit <count>");
            sender.sendMessage("§7Current restock limit: §a" + restockService.getRestockLimitPerDay() + " §7per day");
            return true;
        }

        
        ValidationResult<Integer> limitResult = InputValidator.validateRestockLimit(args[0]);
        if (limitResult.isInvalid()) {
            sender.sendMessage("§c" + limitResult.getFirstError().orElse("Invalid restock limit"));
            return true;
        }

        int limit = limitResult.getValue();
        restockService.setRestockLimitPerDay(limit);
        settingsService.saveSettingToDatabase("restock_limit_per_day", String.valueOf(limit));
        sender.sendMessage("§aSet villager restock limit to §e" + limit + " §aper day.");
        return true;
    }

    private boolean handleUnlimitedRestockCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /villagertrade unlimitedrestock <on|off>");
            return true;
        }

        if (args[0].equalsIgnoreCase("on")) {
            restockService.setUnlimitedRestock(true);
            settingsService.saveSettingToDatabase("unlimited_restock", "true");
            sender.sendMessage("§aUnlimited villager restock enabled!");
            return true;
        } else if (args[0].equalsIgnoreCase("off")) {
            restockService.setUnlimitedRestock(false);
            settingsService.saveSettingToDatabase("unlimited_restock", "false");
            sender.sendMessage("§aUnlimited villager restock disabled!");
            return true;
        } else {
            sender.sendMessage("§cUsage: /villagertrade unlimitedrestock <on|off>");
            return true;
        }
    }

    private boolean handleInstantRestockCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /villagertrade instantrestock <on|off>");
            return true;
        }

        if (args[0].equalsIgnoreCase("on")) {
            restockService.setInstantRestockEnabled(true);
            settingsService.saveSettingToDatabase("instant_restock_enabled", "true");
            sender.sendMessage("§aInstant villager restock enabled!");
            return true;
        } else if (args[0].equalsIgnoreCase("off")) {
            restockService.setInstantRestockEnabled(false);
            settingsService.saveSettingToDatabase("instant_restock_enabled", "false");
            sender.sendMessage("§aInstant villager restock disabled!");
            return true;
        } else {
            sender.sendMessage("§cUsage: /villagertrade instantrestock <on|off>");
            return true;
        }
    }
}
