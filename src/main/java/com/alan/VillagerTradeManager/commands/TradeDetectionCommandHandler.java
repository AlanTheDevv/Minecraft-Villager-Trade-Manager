package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.services.SettingsService;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TradeDetectionCommandHandler implements CommandHandler {

    private final SettingsService settingsService;

    public TradeDetectionCommandHandler(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade tradedetection <on|off|status>");
            boolean isEnabled = settingsService.getBooleanSetting("dynamic_trade_detection_enabled");
            sender.sendMessage("§7Current status: " + (isEnabled ? "§aEnabled" : "§cDisabled"));
            return true;
        }

        String action = args[1].toLowerCase();

        if (action.equals("on")) {
            settingsService.saveSettingToDatabase("dynamic_trade_detection_enabled", "true");
            sender.sendMessage("§aDynamic trade detection enabled!");
        } else if (action.equals("off")) {
            settingsService.saveSettingToDatabase("dynamic_trade_detection_enabled", "false");
            sender.sendMessage("§aDynamic trade detection disabled!");
        } else if (action.equals("status")) {
            boolean isEnabled = settingsService.getBooleanSetting("dynamic_trade_detection_enabled");
            sender.sendMessage("§7Dynamic trade detection is currently: " + (isEnabled ? "§aEnabled" : "§cDisabled"));
        } else {
            sender.sendMessage("§cInvalid action! Use 'on', 'off', or 'status'.");
        }

        return true;
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 2) {
            List<String> completions = Arrays.asList("on", "off", "status");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[1], completions, matches);
            Collections.sort(matches);
            return matches;
        }
        return Collections.emptyList();
    }
}
