package com.alan.VillagerTradeManager.commands;
import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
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
    private final TaskScheduler taskScheduler;
    private final CommandRegistry commandRegistry;
    public VillagerTradeCommand(VillagerTradeManager plugin, SettingsService settingsService,
            TradeService tradeService, RestockService restockService, TaskScheduler taskScheduler) {
        this.plugin = plugin;
        this.settingsService = settingsService;
        this.tradeService = tradeService;
        this.restockService = restockService;
        this.taskScheduler = taskScheduler;
        this.commandRegistry = new CommandRegistry();
        registerCommandHandlers();
    }
    private void registerCommandHandlers() {
        commandRegistry.registerHandler("setprice", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("listtrades", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("resetprice", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("restock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocktime", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocklimit", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("unlimitedrestock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("instantrestock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("on",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("off",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("status",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("memory",
                new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("inspectvillager", new InspectVillagerCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("analyzetrades", new AnalyzeTradesCommandHandler(plugin, tradeService));
        TradeDataCommandHandler tradeDataHandler = new TradeDataCommandHandler(plugin, tradeService);
        commandRegistry.registerHandler("exporttrades", tradeDataHandler);
        commandRegistry.registerHandler("importtrades", tradeDataHandler);
        commandRegistry.registerHandler("cleardynamictrades", tradeDataHandler);
        commandRegistry.registerHandler("tradedetection", new TradeDetectionCommandHandler(settingsService));
        BanItemCommandHandler banItemHandler = new BanItemCommandHandler(settingsService);
        commandRegistry.registerHandler("banitem", banItemHandler);
        commandRegistry.registerHandler("unbanitem", banItemHandler);
        commandRegistry.registerHandler("listbanneditems", banItemHandler);
        commandRegistry.registerHandler("help", new HelpCommandHandler(plugin, taskScheduler));
        commandRegistry.registerHandler("wanderer",
                new WanderingTraderCommandHandler(plugin, plugin.getWanderingTraderService()));
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§cUsage: /vtrade help");
            sender.sendMessage(
                    "§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
            return true;
        }
        String subCommand = args[0].toLowerCase();
        if (commandRegistry.isCommandRegistered(subCommand)) {
            return commandRegistry.handleCommand(sender, subCommand, args);
        }
        sender.sendMessage("§cUsage: /vtrade help");
        sender.sendMessage(
                "§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
        return true;
    }
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            List<String> commands = Arrays.asList(
                    "on", "off", "status", "setprice", "listtrades", "resetprice",
                    "inspectvillager", "analyzetrades", "exporttrades", "importtrades",
                    "cleardynamictrades", "tradedetection",
                    "restock", "restocktime", "restocklimit", "unlimitedrestock", "instantrestock",
                    "banitem", "unbanitem", "listbanneditems", "memory", "help",
                    "wanderer");
            StringUtil.copyPartialMatches(args[0], commands, completions);
            Collections.sort(completions);
            return completions;
        } else {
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
