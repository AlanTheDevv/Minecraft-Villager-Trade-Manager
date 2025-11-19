package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class VillagerTradeCommand implements CommandExecutor, TabCompleter {

    private final VillagerTradeManager plugin;
    private final SettingsService settingsService;
    private final TradeService tradeService;
    private final RestockService restockService;
    private final CommandRegistry commandRegistry;

    public VillagerTradeCommand(VillagerTradeManager plugin, SettingsService settingsService,
            TradeService tradeService, RestockService restockService) {
        this.plugin = plugin;
        this.settingsService = settingsService;
        this.tradeService = tradeService;
        this.restockService = restockService;

        this.commandRegistry = new CommandRegistry();
        registerCommandHandlers();
    }

    private void registerCommandHandlers() {
        // Price Management
        commandRegistry.registerHandler("setprice", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("listtrades", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("resetprice", new PriceCommandHandler(plugin, tradeService));

        // Restock Management
        commandRegistry.registerHandler("restock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocktime", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocklimit", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("unlimitedrestock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("instantrestock", new RestockCommandHandler(restockService, settingsService));

        // Admin/System
        commandRegistry.registerHandler("on",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("off",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("status",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("memory",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));

        // Villager Inspection & Analysis
        commandRegistry.registerHandler("inspectvillager", new InspectVillagerCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("analyzetrades", new AnalyzeTradesCommandHandler(plugin, tradeService));

        // Trade Data Management
        TradeDataCommandHandler tradeDataHandler = new TradeDataCommandHandler(plugin, tradeService);
        commandRegistry.registerHandler("exporttrades", tradeDataHandler);
        commandRegistry.registerHandler("importtrades", tradeDataHandler);
        commandRegistry.registerHandler("cleardynamictrades", tradeDataHandler);

        // Trade Detection
        commandRegistry.registerHandler("tradedetection", new TradeDetectionCommandHandler(settingsService));

        // Item Banning
        BanItemCommandHandler banItemHandler = new BanItemCommandHandler(settingsService);
        commandRegistry.registerHandler("banitem", banItemHandler);
        commandRegistry.registerHandler("unbanitem", banItemHandler);
        commandRegistry.registerHandler("listbanneditems", banItemHandler);

        // Trade Enhancements
        TradeEnhancementCommandHandler enhancementHandler = new TradeEnhancementCommandHandler(plugin, plugin.getTradeEnhancementService());
        commandRegistry.registerHandler("addprerequisite", enhancementHandler);
        commandRegistry.registerHandler("removeprerequisite", enhancementHandler);
        commandRegistry.registerHandler("listprerequisites", enhancementHandler);
        commandRegistry.registerHandler("addchain", enhancementHandler);
        commandRegistry.registerHandler("removechain", enhancementHandler);
        commandRegistry.registerHandler("listchains", enhancementHandler);
        commandRegistry.registerHandler("enhancementstats", enhancementHandler);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(
                    "§cUsage: /vtrade <on|off|status|setprice|listtrades|resetprice|inspectvillager|analyzetrades|exporttrades|importtrades|cleardynamictrades|tradedetection|restock|restocktime|restocklimit|unlimitedrestock|instantrestock|banitem|unbanitem|listbanneditems|addprerequisite|removeprerequisite|listprerequisites|addchain|removechain|listchains|enhancementstats>");
            sender.sendMessage(
                    "§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        // Delegate to the appropriate command handler
        if (commandRegistry.isCommandRegistered(subCommand)) {
            return commandRegistry.handleCommand(sender, subCommand, args);
        }

        sender.sendMessage(
                "§cUsage: /vtrade <on|off|status|setprice|listtrades|resetprice|inspectvillager|analyzetrades|exporttrades|importtrades|cleardynamictrades|tradedetection|restock|restocktime|restocklimit|unlimitedrestock|instantrestock|banitem|unbanitem|listbanneditems|addprerequisite|removeprerequisite|listprerequisites|addchain|removechain|listchains|enhancementstats>");
        sender.sendMessage(
                "§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            // User is typing the subcommand, show available subcommand completions
            List<String> completions = new ArrayList<>();
            List<String> commands = Arrays.asList(
                    "on", "off", "status", "setprice", "listtrades", "resetprice",
                    "inspectvillager", "analyzetrades", "exporttrades", "importtrades",
                    "cleardynamictrades", "tradedetection",
                    "restock", "restocktime", "restocklimit", "unlimitedrestock", "instantrestock",
                    "banitem", "unbanitem", "listbanneditems", "memory",
                    "addprerequisite", "removeprerequisite", "listprerequisites",
                    "addchain", "removechain", "listchains", "enhancementstats");

            StringUtil.copyPartialMatches(args[0], commands, completions);
            Collections.sort(completions);
            return completions;
        } else {
            // Delegate tab completion for registered commands
            String subCommand = args[0].toLowerCase();
            if (commandRegistry.isCommandRegistered(subCommand)) {
                List<String> completions = commandRegistry.getTabCompletions(sender, subCommand, args);
                if (completions != null) {
                    return completions;
                }
            }
        }
        return Collections.emptyList();
    }
}
