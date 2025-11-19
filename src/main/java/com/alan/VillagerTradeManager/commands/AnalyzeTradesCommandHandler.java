package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.TradeRegistry;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyzeTradesCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;

    public AnalyzeTradesCommandHandler(VillagerTradeManager plugin, TradeService tradeService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        sender.sendMessage("§6=== Trade Analysis ===");

        try {
            Map<String, Integer> stats = plugin.getDynamicTradeStorageService().getTradeStatistics().get();

            sender.sendMessage("§7Dynamic Trade Detection:");
            sender.sendMessage("  §7Total Detected Trades: §a" + stats.getOrDefault("total", 0));
            sender.sendMessage("  §7Active Trades: §a" + stats.getOrDefault("total", 0));
            sender.sendMessage("  §7Unique Trade Types: §a" + stats.size());
            sender.sendMessage("  §7Last Detection: §a" + "Real-time");

            if (!stats.isEmpty()) {
                sender.sendMessage("");
                sender.sendMessage("§7Trades by Profession:");
                stats.entrySet().stream()
                        .filter(entry -> !entry.getKey().equals("total"))
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .forEach(entry -> {
                            String professionDisplay = TradeRegistry.getProfessionDisplayName(entry.getKey());
                            sender.sendMessage("  §7" + professionDisplay + ": §a" + entry.getValue());
                        });
            }

        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            sender.sendMessage("§cFailed to retrieve trade statistics: " + e.getMessage());
        }

        Map<String, Integer> customPrices = tradeService.getCustomPrices();
        sender.sendMessage("");
        sender.sendMessage("§7Custom Pricing:");
        sender.sendMessage("  §7Total Custom Prices: §a" + customPrices.size());

        if (!customPrices.isEmpty()) {
            Map<String, Integer> professionPrices = new HashMap<>();
            for (String key : customPrices.keySet()) {
                String profession = key.split("_")[0];
                professionPrices.put(profession, professionPrices.getOrDefault(profession, 0) + 1);
            }

            sender.sendMessage("  §7Prices by Profession:");
            professionPrices.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .forEach(entry -> {
                        String professionDisplay = TradeRegistry.getProfessionDisplayName(entry.getKey());
                        sender.sendMessage("    §7" + professionDisplay + ": §a" + entry.getValue());
                    });
        }

        return true;
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
